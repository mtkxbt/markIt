package me.mytkyaw.markit.data

import me.mytkyaw.markit.model.Bookmark
import java.net.URI
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class NormalizedUrlResult(
    val valid: Boolean,
    val url: String = "",
    val domain: String = "",
    val error: String? = null,
)

object UrlUtils {
    private val schemeRegex = Regex("^[a-zA-Z][a-zA-Z\\d+\\-.]*://")
    private val wwwPrefixRegex = Regex("^www\\.", RegexOption.IGNORE_CASE)
    private val sharedUrlRegex = Regex("https?://[^\\s<>\"']+", RegexOption.IGNORE_CASE)
    private val trailingPunctuationRegex = Regex("[.,!?;:)]+$")
    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM d, yyyy, h:mm a", Locale.US)

    fun normalizeBookmarkUrl(rawInput: String): NormalizedUrlResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return NormalizedUrlResult(valid = false, error = "Please enter a URL.")
        }

        val candidate = if (schemeRegex.containsMatchIn(trimmed)) trimmed else "https://$trimmed"

        return try {
            val uri = URI(candidate)
            val scheme = uri.scheme?.lowercase(Locale.US)
            if (scheme != "http" && scheme != "https") {
                return NormalizedUrlResult(
                    valid = false,
                    error = "Only http:// and https:// links are supported.",
                )
            }

            val host = uri.host?.lowercase(Locale.US)
            if (host.isNullOrBlank() || !host.contains('.')) {
                return NormalizedUrlResult(
                    valid = false,
                    error = "Please enter a valid domain name (for example, example.com).",
                )
            }

            val normalizedPath = if (uri.rawPath.isNullOrEmpty()) "/" else uri.rawPath
            val rebuiltUri = URI(
                scheme,
                uri.rawUserInfo,
                host,
                uri.port,
                normalizedPath,
                uri.rawQuery,
                uri.rawFragment,
            )

            val finalUrl = rebuiltUri.toASCIIString()
            if (finalUrl.length > 2048) {
                return NormalizedUrlResult(
                    valid = false,
                    error = "URL must be 2,048 characters or fewer.",
                )
            }

            val cleanDomain = host.replaceFirst(wwwPrefixRegex, "").take(255)
            NormalizedUrlResult(valid = true, url = finalUrl, domain = cleanDomain)
        } catch (_: Exception) {
            NormalizedUrlResult(valid = false, error = "Please enter a valid web address.")
        }
    }

    fun getUrlComparisonKey(rawInput: String): String? {
        val normalized = normalizeBookmarkUrl(rawInput)
        if (!normalized.valid) return null

        return try {
            val uri = URI(normalized.url)
            val host = uri.host?.replaceFirst(wwwPrefixRegex, "")?.lowercase(Locale.US) ?: return null
            val port = if (uri.port != -1) ":${uri.port}" else ""
            val path = (uri.rawPath ?: "").trimEnd('/')
            val search = if (!uri.rawQuery.isNullOrEmpty()) "?${uri.rawQuery}" else ""
            "$host$port$path$search"
        } catch (_: Exception) {
            null
        }
    }

    fun buildUrlDuplicateIndex(bookmarks: List<Bookmark>): Map<String, Bookmark> {
        val index = LinkedHashMap<String, Bookmark>(bookmarks.size)
        for (bookmark in bookmarks) {
            val key = getUrlComparisonKey(bookmark.url)
            if (key != null && !index.containsKey(key)) {
                index[key] = bookmark
            }
        }
        return index
    }

    fun findDuplicateBookmark(
        rawInput: String,
        duplicateIndex: Map<String, Bookmark>,
        excludeId: String? = null,
    ): Bookmark? {
        val targetKey = getUrlComparisonKey(rawInput) ?: return null
        val match = duplicateIndex[targetKey] ?: return null
        if (excludeId != null && match.id == excludeId) return null
        return match
    }

    fun getSafeExternalUrl(rawUrl: String): String? {
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase(Locale.US)
            if ((scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()) {
                uri.toASCIIString()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun extractSharedUrl(rawText: String?): String? {
        val trimmed = rawText?.trim().orEmpty()
        if (trimmed.isEmpty()) return null

        val matched = sharedUrlRegex.find(trimmed)?.value
            ?.replace(trailingPunctuationRegex, "")
        if (matched != null) {
            return getSafeExternalUrl(matched) ?: normalizeBookmarkUrl(matched).takeIf { it.valid }?.url
        }

        val normalized = normalizeBookmarkUrl(trimmed)
        return if (normalized.valid) normalized.url else null
    }

    fun formatShortDateTime(isoString: String): String {
        return try {
            val instant = try {
                Instant.parse(isoString)
            } catch (_: Exception) {
                OffsetDateTime.parse(isoString).toInstant()
            }
            instant.atZone(ZoneId.systemDefault()).format(dateFormatter)
        } catch (_: Exception) {
            ""
        }
    }
}
