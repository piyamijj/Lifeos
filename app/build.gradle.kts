import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.kapt)
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.serialization)
}

// Local overrides (never committed): local.properties may contain AI_DEFAULT_API_KEY=...
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

/** Build input: environment variable first, then local.properties, then [fallback]. Blank counts as unset. */
fun buildInput(name: String, fallback: String = ""): String =
    System.getenv(name)?.trim()?.takeIf { it.isNotEmpty() }
        ?: localProps.getProperty(name)?.trim()?.takeIf { it.isNotEmpty() }
        ?: fallback

fun buildConfigString(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.lifeos.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.lifeos.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // libXray ships 4 ABIs (~50 MB); keep the common ones to limit APK size.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
        vectorDrawables {
            useSupportLibrary = true
        }

        // RSS feeds default (override via Settings UI — NOT hardcoded keys)
        buildConfigField("String", "DEFAULT_NEWS_RSS_TR", "\"https://www.hurriyet.com.tr/rss/gundem\"")
        buildConfigField("String", "DEFAULT_NEWS_RSS_FA", "\"https://www.radiofarda.com/api/zrxmgynbei\"")

        // Default AI provider. Every value can be changed without touching code, through environment
        // variables or local.properties (see docs/PROGRESS.md). AI_DEFAULT_PROVIDER: openai | gemini | anthropic.
        // The key is never written to the repo; empty if unset.
        buildConfigField("String", "AI_DEFAULT_PROVIDER", buildConfigString(buildInput("AI_DEFAULT_PROVIDER", "openai")))
        buildConfigField("String", "AI_DEFAULT_BASE_URL", buildConfigString(buildInput("AI_DEFAULT_BASE_URL", "https://api.groq.com/openai/v1")))
        buildConfigField("String", "AI_DEFAULT_MODEL", buildConfigString(buildInput("AI_DEFAULT_MODEL", "qwen/qwen3.8-27b")))
        // Answer limit of the default profile (OpenAI-compatible only). Groq's free tier allows 1000 output tokens per minute.
        buildConfigField("int", "AI_DEFAULT_MAX_TOKENS", "${buildInput("AI_DEFAULT_MAX_TOKENS", "900").toInt()}")
        buildConfigField("String", "AI_DEFAULT_API_KEY", buildConfigString(buildInput("AI_DEFAULT_API_KEY")))
        buildConfigField("String", "VLESS_DEFAULT_URL", buildConfigString(buildInput("VLESS_DEFAULT_URL")))
        // SHA-256 (hex, comma separated) of retired default links: an install that has one of them saved
        // as "own link" moves to the new default. Optional.
        buildConfigField("String", "VLESS_RETIRED_SHA256", buildConfigString(buildInput("VLESS_RETIRED_SHA256")))
    }

    signingConfigs {
        create("release") {
            val keystoreFile = System.getenv("KEYSTORE_PATH") ?: ""
            val keystorePass = System.getenv("KEYSTORE_PASSWORD") ?: ""
            val keyAlias = System.getenv("KEY_ALIAS") ?: ""
            val keyPass = System.getenv("KEY_PASSWORD") ?: ""
            if (keystoreFile.isNotEmpty()) {
                storeFile = file(keystoreFile)
                storePassword = keystorePass
                this.keyAlias = keyAlias
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true // java.time on minSdk 24
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.12" // matches Kotlin 1.9.23
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")
    // libXray AAR is optional at compile time (used via reflection); fetch with scripts/fetch-libxray.sh
    if (file("libs/libXray.aar").exists()) {
        implementation(files("libs/libXray.aar"))
    }
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons)
    implementation(libs.lifecycle.viewmodel.compose)

    // Hilt DI
    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.hilt.work)
    kapt(libs.androidx.hilt.compiler)
    implementation(libs.lifecycle.service)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    kapt(libs.room.compiler)

    // Network
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    // Navigation
    implementation(libs.navigation.compose)

    // Image loading
    implementation(libs.coil.compose)

    // Security
    implementation(libs.security.crypto)
    implementation(libs.datastore.preferences)

    // CameraX
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)

    // Permissions
    implementation(libs.accompanist.permissions)

    // WorkManager
    implementation(libs.work.runtime)

    // Location
    implementation(libs.play.services.location)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Serialization
    implementation(libs.kotlinx.serialization.json)

    // HTML/RSS parsing
    implementation(libs.jsoup)

    // Lottie animations
    implementation(libs.lottie.compose)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.room.testing)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

kapt {
    correctErrorTypes = true
}
