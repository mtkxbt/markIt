package me.mytkyaw.markit.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import me.mytkyaw.markit.BuildConfig
import me.mytkyaw.markit.model.ReleaseUpdateInfo
import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.Locale

@Serializable
private data class GitHubReleaseDto(
    val tag_name: String = "",
    val name: String = "",
    val body: String = "",
    val html_url: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    val browser_download_url: String = "",
    val size: Long = 0L,
)

sealed interface InstallLaunchResult {
    data object InstallerOpened : InstallLaunchResult
    data object PermissionRequired : InstallLaunchResult
    data class Failed(val message: String) : InstallLaunchResult
}

object GitHubUpdater {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val trustedAssetHosts = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com",
    )

    suspend fun checkForUpdate(): ReleaseUpdateInfo? = withContext(Dispatchers.IO) {
        val repo = BuildConfig.GITHUB_REPO.trim().trim('/')
        if (!repo.contains('/')) return@withContext null

        val client = HttpClient(OkHttp) {
            followRedirects = true
        }
        try {
            val response = client.get("https://api.github.com/repos/$repo/releases/latest") {
                header("Accept", "application/vnd.github+json")
                header("User-Agent", "markIt-Android/${BuildConfig.VERSION_NAME}")
            }
            if (!response.status.isSuccess()) return@withContext null

            val bodyText: String = response.body()
            val release = json.decodeFromString<GitHubReleaseDto>(bodyText)
            if (release.draft || release.prerelease) return@withContext null

            val remoteVersion = normalizeVersion(release.tag_name)
            if (!isNewerVersion(remoteVersion, BuildConfig.VERSION_NAME)) {
                return@withContext null
            }

            val apkAsset = pickBestApkAsset(release.assets) ?: return@withContext null
            if (!isTrustedGitHubUrl(apkAsset.browser_download_url)) {
                return@withContext null
            }

            ReleaseUpdateInfo(
                versionName = remoteVersion,
                releaseTitle = release.name.ifBlank { "markIt v$remoteVersion" },
                releaseNotes = release.body.trim(),
                apkDownloadUrl = apkAsset.browser_download_url,
                htmlUrl = if (isTrustedGitHubUrl(release.html_url)) release.html_url else "",
                apkSizeBytes = apkAsset.size,
            )
        } catch (_: Exception) {
            null
        } finally {
            client.close()
        }
    }

    suspend fun cleanupStaleUpdates(context: Context) = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(context.filesDir, "updates")
            if (updatesDir.exists()) {
                updatesDir.listFiles()?.forEach { it.delete() }
            }
        } catch (_: Exception) {
        }
    }

    suspend fun downloadAndPrepareApk(
        context: Context,
        release: ReleaseUpdateInfo,
        onProgress: (Float?) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        require(isTrustedGitHubUrl(release.apkDownloadUrl)) { "Untrusted update download URL." }

        val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
        val updatesCanonical = updatesDir.canonicalPath
        val tempFile = File(updatesDir, "markit-update.apk.part")
        val targetFile = File(updatesDir, "markit-update.apk")
        require(tempFile.canonicalPath.startsWith("$updatesCanonical${File.separator}")) {
            "Invalid temporary update path."
        }
        require(targetFile.canonicalPath.startsWith("$updatesCanonical${File.separator}")) {
            "Invalid target update path."
        }
        tempFile.delete()

        val client = HttpClient(OkHttp) {
            followRedirects = true
        }
        try {
            client.prepareGet(release.apkDownloadUrl) {
                header("User-Agent", "markIt-Android/${BuildConfig.VERSION_NAME}")
            }.execute { response: HttpResponse ->
                if (!response.status.isSuccess()) {
                    throw IllegalStateException("Download failed (${response.status.value}).")
                }

                val finalUrl = response.call.request.url
                val finalScheme = finalUrl.protocol.name.lowercase(Locale.US)
                val finalHost = finalUrl.host.lowercase(Locale.US)
                require(finalScheme == "https" && isTrustedHost(finalHost)) {
                    "Unexpected redirect target: $finalScheme://$finalHost"
                }

                val totalBytes = response.contentLength() ?: release.apkSizeBytes
                val channel: ByteReadChannel = response.body()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var copied = 0L

                tempFile.outputStream().buffered().use { output ->
                    while (true) {
                        val read = channel.readAvailable(buffer, 0, buffer.size)
                        if (read < 0) break
                        if (read == 0) continue
                        output.write(buffer, 0, read)
                        copied += read
                        if (totalBytes > 0L) {
                            onProgress((copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        } else {
                            onProgress(null)
                        }
                    }
                }

                if (copied <= 0L) {
                    throw IllegalStateException("Downloaded APK is empty.")
                }
            }

            verifyDownloadedApkSignature(context, tempFile)

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            targetFile
        } finally {
            tempFile.delete()
            client.close()
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): InstallLaunchResult {
        return try {
            val updatesDir = File(context.filesDir, "updates")
            require(apkFile.canonicalPath.startsWith("${updatesDir.canonicalPath}${File.separator}")) {
                "Invalid APK path."
            }
            verifyDownloadedApkSignature(context, apkFile)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
                return InstallLaunchResult.PermissionRequired
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                apkFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallLaunchResult.InstallerOpened
        } catch (err: Exception) {
            InstallLaunchResult.Failed(err.message ?: "Unable to launch Android package installer.")
        }
    }

    @Suppress("DEPRECATION")
    private fun verifyDownloadedApkSignature(context: Context, apkFile: File) {
        val pm = context.packageManager
        val installedFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, installedFlags)
            ?: throw IllegalStateException("Downloaded file is not a valid Android APK.")

        if (archiveInfo.packageName != context.packageName) {
            throw IllegalStateException("Downloaded APK package mismatch.")
        }

        val installedInfo = pm.getPackageInfo(context.packageName, installedFlags)
        val installedDigests = extractSignerDigests(installedInfo)
        val archiveDigests = extractSignerDigests(archiveInfo)

        if (installedDigests.isEmpty() || archiveDigests.isEmpty() || installedDigests != archiveDigests) {
            throw IllegalStateException("Downloaded APK signing certificate does not match.")
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSignerDigests(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            when {
                signingInfo == null -> emptyArray()
                signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners
                else -> signingInfo.signingCertificateHistory
            }
        } else {
            info.signatures ?: emptyArray()
        }

        val sha256 = MessageDigest.getInstance("SHA-256")
        return signatures.mapTo(HashSet()) { sig ->
            sha256.digest(sig.toByteArray()).joinToString("") { byte -> "%02x".format(byte) }
        }
    }

    private fun pickBestApkAsset(assets: List<GitHubAssetDto>): GitHubAssetDto? {
        val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (apks.isEmpty()) return null
        return apks.firstOrNull { !it.name.contains("debug", ignoreCase = true) } ?: apks.first()
    }

    private fun isTrustedGitHubUrl(rawUrl: String): Boolean {
        return try {
            val uri = URI(rawUrl.trim())
            uri.scheme.equals("https", ignoreCase = true) && isTrustedHost(uri.host?.lowercase(Locale.US).orEmpty())
        } catch (_: Exception) {
            false
        }
    }

    private fun isTrustedHost(host: String): Boolean {
        return host in trustedAssetHosts || host.endsWith(".githubusercontent.com")
    }

    private fun normalizeVersion(raw: String): String {
        return raw.trim().removePrefix("v").removePrefix("V")
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = parseSemverParts(remote)
        val currentParts = parseSemverParts(current)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseSemverParts(version: String): List<Int> {
        val core = normalizeVersion(version).substringBefore('-').substringBefore('+')
        return core.split('.').map { it.toIntOrNull() ?: 0 }
    }
}
