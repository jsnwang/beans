import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

val geminiApiKey: String = run {
    val f = rootProject.file("local.properties")
    if (!f.exists()) "" else Properties().apply { load(FileInputStream(f)) }.getProperty("gemini.api.key", "")
}

android {
    namespace = "com.moo.beans"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.moo.beans"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 4
        versionName = "2.0"
        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")

        // NobodyWho's llama.cpp lib (libnobodywho_uniffi.so) ships only for 64-bit ABIs, and an
        // on-device LLM needs a 64-bit device anyway. Restrict ABIs so Play never serves a build
        // missing the native lib to a 32-bit device.
        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    ndkVersion = "28.0.12433566"

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":composeApp"))

    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.graphics.path)
    implementation(libs.koin.android)

    debugImplementation("androidx.compose.ui:ui-tooling")
}
