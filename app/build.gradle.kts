import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseStoreBase64 = providers.environmentVariable("ZIZO_KEYSTORE_BASE64").orElse(providers.environmentVariable("LILI8K_KEYSTORE_BASE64")).orNull
val releaseStorePassword = providers.environmentVariable("ZIZO_KEYSTORE_PASSWORD").orElse(providers.environmentVariable("LILI8K_KEYSTORE_PASSWORD")).orNull
val releaseKeyAlias = providers.environmentVariable("ZIZO_KEY_ALIAS").orElse(providers.environmentVariable("LILI8K_KEY_ALIAS")).orNull
val releaseKeyPassword = providers.environmentVariable("ZIZO_KEY_PASSWORD").orElse(providers.environmentVariable("LILI8K_KEY_PASSWORD")).orNull
// Decode the optional release keystore defensively. A malformed or truncated
// GitHub secret must not prevent unit tests or the debug APK from building.
val decodedReleaseStore = releaseStoreBase64
    ?.takeIf { it.isNotBlank() }
    ?.let { encoded -> runCatching { Base64.getMimeDecoder().decode(encoded) }.getOrNull() }

val hasReleaseSigning = decodedReleaseStore != null &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

val releaseKeystoreFile = if (hasReleaseSigning) {
    rootProject.layout.buildDirectory.file("signing/zizo-cinema-release.jks").get().asFile.apply {
        parentFile.mkdirs()
        writeBytes(decodedReleaseStore!!)
    }
} else {
    null
}

android {
    namespace = "com.zizocinema.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zizocinema.app"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
        // BuildConfig is used by the in-app version diagnostics.
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.5.1")
    implementation("androidx.media3:media3-exoplayer-dash:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("io.coil-kt:coil-svg:2.7.0")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.guava:guava:33.3.1-android")
    testImplementation("junit:junit:4.13.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
