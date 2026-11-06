import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
}

// OneDrive locks folders under Desktop while Gradle deletes and recreates them.
val localAppData = System.getenv("LOCALAPPDATA") ?: System.getProperty("java.io.tmpdir")
layout.buildDirectory.set(file("$localAppData/campus-companion-app-build"))

val localProperties = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")
    if (propertiesFile.exists()) propertiesFile.inputStream().use { load(it) }
}
val mapsApiKey = localProperties.getProperty("MAPS_API_KEY")
    .orEmpty()
    .ifBlank { providers.gradleProperty("MAPS_API_KEY").orNull.orEmpty() }
    .ifBlank { System.getenv("MAPS_API_KEY").orEmpty() }
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")
val apiBaseUrl = localProperties.getProperty("API_BASE_URL")
    .orEmpty()
    .ifBlank { providers.gradleProperty("API_BASE_URL").orNull.orEmpty() }
    .ifBlank { System.getenv("API_BASE_URL").orEmpty() }
    // Hosted API (Fly.io) so physical phones / markers work without a local server.
    .ifBlank { "https://campus-companion-api.fly.dev/" }
    .let { if (it.endsWith("/")) it else "$it/" }
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")

android {
    namespace = "com.example.campus_companion_prog"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.campus_companion_prog"
        minSdk = 26
        targetSdk = 36
        versionCode = 6
        versionName = "1.4-location-weather"
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        buildConfigField("String", "MAPS_API_KEY", "\"$mapsApiKey\"")
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val storeFilePath = localProperties.getProperty("STORE_FILE").orEmpty()
    val storePassword = localProperties.getProperty("STORE_PASSWORD").orEmpty()
    val keyAlias = localProperties.getProperty("KEY_ALIAS").orEmpty()
    val keyPassword = localProperties.getProperty("KEY_PASSWORD").orEmpty()
    val hasReleaseSigning = listOf(storeFilePath, storePassword, keyAlias, keyPassword)
        .all { it.isNotBlank() }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(storeFilePath)
                this.storePassword = storePassword
                this.keyAlias = keyAlias
                this.keyPassword = keyPassword
            }
        }
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
        viewBinding = true
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.material)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.play.services.maps)
    implementation(libs.play.services.location)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.messaging)
    implementation(libs.coil)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.security.crypto)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}
