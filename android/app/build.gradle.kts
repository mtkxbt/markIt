import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

fun loadEnvValue(key: String, fallbackKey: String? = null): String {
    System.getenv(key)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    if (fallbackKey != null) {
        System.getenv(fallbackKey)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    }

    val localPropsFile = rootProject.file("local.properties")
    if (localPropsFile.exists()) {
        val props = Properties()
        localPropsFile.inputStream().use { props.load(it) }
        props.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        if (fallbackKey != null) {
            props.getProperty(fallbackKey)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        }
    }

    val rootEnvFile = rootProject.file("../.env")
    if (rootEnvFile.exists()) {
        val keys = listOfNotNull(key, fallbackKey)
        rootEnvFile.readLines().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isNotEmpty() && !line.startsWith("#") && line.contains("=")) {
                val eqIndex = line.indexOf("=")
                val k = line.substring(0, eqIndex).trim()
                if (k in keys) {
                    val v = line.substring(eqIndex + 1).trim().removeSurrounding("\"").removeSurrounding("'")
                    if (v.isNotEmpty()) return v
                }
            }
        }
    }

    return ""
}

fun String.toBuildConfigLiteral(): String {
    val escaped = replace("\\", "\\\\").replace("\"", "\\\"")
    return "\"$escaped\""
}

val resolvedVersionName =
    (project.findProperty("appVersionName")?.toString()?.takeIf { it.isNotBlank() }
        ?: System.getenv("APP_VERSION_NAME")?.takeIf { it.isNotBlank() }
        ?: "1.0.0")
        .removePrefix("v")

val resolvedVersionCode =
    project.findProperty("appVersionCode")?.toString()?.toIntOrNull()
        ?: System.getenv("APP_VERSION_CODE")?.toIntOrNull()
        ?: 1

val resolvedSupabaseUrl = loadEnvValue("SUPABASE_URL", "VITE_SUPABASE_URL")
val resolvedSupabaseKey = loadEnvValue("SUPABASE_PUBLISHABLE_KEY", "VITE_SUPABASE_PUBLISHABLE_KEY")
val resolvedGithubRepo =
    System.getenv("GITHUB_REPO")?.takeIf { it.isNotBlank() }
        ?: project.findProperty("githubRepo")?.toString()?.takeIf { it.isNotBlank() }
        ?: "mtkxbt/markit"

android {
    namespace = "me.mytkyaw.markit"
    compileSdk = 35

    defaultConfig {
        applicationId = "me.mytkyaw.markit"
        minSdk = 26
        targetSdk = 35
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName

        buildConfigField("String", "SUPABASE_URL", resolvedSupabaseUrl.toBuildConfigLiteral())
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", resolvedSupabaseKey.toBuildConfigLiteral())
        buildConfigField("String", "GITHUB_REPO", resolvedGithubRepo.toBuildConfigLiteral())
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.realtime)

    implementation(libs.ktor.client.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
}
