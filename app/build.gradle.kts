import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

// Version comes from CI as -Pversion=1.0.N
val versionStr = if (version == "unspecified") "1.0.0" else version.toString()
val versionParts = versionStr.split('.').map { it.toIntOrNull() ?: 0 } + listOf(0, 0, 0)

android {
    namespace = "app.senda.launcher"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.senda.launcher"
        minSdk = 26
        targetSdk = 36
        versionName = versionStr
        versionCode = versionParts[0] * 1_000_000 + versionParts[1] * 10_000 + versionParts[2]
    }

    signingConfigs {
        val keystoreFile = file("keystore.jks")
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = keystoreFile
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEYSTORE_ENTRY_ALIAS")
                keyPassword = System.getenv("KEYSTORE_ENTRY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

base {
    archivesName = "senda-launcher-$versionStr"
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
}
