import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Optional production signing: point -PreleaseSigningProperties=<file> or the
// RELEASE_SIGNING_PROPERTIES environment variable at a properties file, or put
// release-signing.properties in the compose/ root (git-ignored). Without it,
// release builds fall back to the debug key for development verification only.
val releaseSigningPropertiesPath =
    providers.gradleProperty("releaseSigningProperties").orNull
        ?: providers.environmentVariable("RELEASE_SIGNING_PROPERTIES").orNull
val releaseSigningPropertiesFile = releaseSigningPropertiesPath
    ?.let { file(it) }
    ?: rootProject.file("release-signing.properties")
val releaseSigningProperties = Properties().apply {
    if (releaseSigningPropertiesFile.exists()) {
        releaseSigningPropertiesFile.inputStream().use { load(it) }
    }
}
val hasReleaseSigning = releaseSigningPropertiesFile.exists() &&
    releaseSigningProperties.getProperty("storeFile")?.isNotBlank() == true

// Development builds keep the `.compose` application id so they can be
// installed alongside the Flutter baseline. The default version pair is bumped
// every iteration by +0.01 on the patch part and +1 on versionCode
// (1.2.21/3 -> 1.2.22/4 -> 1.2.23/5 ...), and the GitHub Release tag/name
// follows the APK versionName (v1.2.22, v1.2.23 ...).
// Release rehearsals and the final package switch can override these without
// editing this file, e.g.:
//   -PcomposeApplicationId=com.yuzuriha.inori.comics
//   -PcomposeVersionCode=6 -PcomposeVersionName=1.2.24
val composeApplicationId = providers.gradleProperty("composeApplicationId").orNull
    ?.trim()
    .orEmpty()
    .ifEmpty { "com.yuzuriha.inori.comics.compose" }
val composeVersionCode = providers.gradleProperty("composeVersionCode").orNull
    ?.trim()
    ?.toIntOrNull()
    ?: 5
val composeVersionName = providers.gradleProperty("composeVersionName").orNull
    ?.trim()
    .orEmpty()
    .ifEmpty { "1.2.23" }
require(composeVersionCode > 0) { "composeVersionCode must be a positive integer" }
require(
    Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$").matches(composeApplicationId),
) { "composeApplicationId is not a valid application id: $composeApplicationId" }

// Launcher label follows the package switch: the dev id keeps the "Dev"
// suffix so both clients can be told apart, while the official package uses
// the Flutter-compatible production name. Override with -PcomposeAppLabel=...
val composeAppLabel = providers.gradleProperty("composeAppLabel").orNull
    ?.trim()
    .orEmpty()
    .ifEmpty {
        if (composeApplicationId == "com.yuzuriha.inori.comics") {
            "Yuzuriha  Comics"
        } else {
            "Yuzuriha  Comics Dev"
        }
    }

android {
    namespace = "com.yuzuriha.inori.comics"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        // Defaults to the development id so the native rewrite can be
        // installed alongside the Flutter baseline. Override with
        // -PcomposeApplicationId=com.yuzuriha.inori.comics at parity.
        applicationId = composeApplicationId
        minSdk = 28
        targetSdk = 37
        versionCode = composeVersionCode
        versionName = composeVersionName
        // Quoted so Android keeps the intentional double space in the name
        // (the Flutter baseline label is "Yuzuriha  Comics").
        resValue("string", "app_name", "\"$composeAppLabel\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    // miuix-nav 0.9.5-beta02 ships JVM 21 bytecode (its public `entry<T>` DSL is inline),
    // so callers must compile with the same JVM target.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseSigningProperties.getProperty("storeFile").trim())
                storePassword = releaseSigningProperties.getProperty("storePassword")
                keyAlias = releaseSigningProperties.getProperty("keyAlias")
                keyPassword = releaseSigningProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        // R8-minified but still debuggable (debug signing + debug variant of
        // libraries). Used to walk through every screen on device with adb
        // injected data and catch shrinker regressions; never shipped.
        create("minifiedDebug") {
            initWith(getByName("debug"))
            isDebuggable = true
            isMinifyEnabled = true
            isShrinkResources = true
            matchingFallbacks += listOf("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigationevent.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.miuix.ui)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.icons)
    implementation(libs.miuix.glass.icons)
    implementation(libs.miuix.glass)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.nav)
    implementation(libs.miuix.material)

    testImplementation(libs.junit)
}
