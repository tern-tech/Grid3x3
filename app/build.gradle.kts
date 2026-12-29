plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "io.github.tern_tech.grid3x3"
    compileSdk {
        version = release(37)
    }
    lint {
        disable += "ExpiredTargetSdkVersion"
    }

    defaultConfig {
        applicationId = "io.github.tern_tech.grid3x3"
        minSdk = 24
        targetSdk = 28
        versionCode = 4
        versionName = "0.3.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
}
