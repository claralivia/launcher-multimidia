plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.claralivia.launcher"
    compileSdk = 34

    defaultConfig {
        // The head unit's quick-boot manager only keeps a fixed list of packages alive; this name is on it.
        applicationId = "com.android.launcher"
        minSdk = 24
        targetSdk = 27
        versionCode = 2
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Sideloaded over adb or USB; it is never distributed through a store.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    buildFeatures { buildConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions { jvmTarget = "17" }

    lint { disable += "ExpiredTargetSdkVersion" }

    androidResources { noCompress += "webp" }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
