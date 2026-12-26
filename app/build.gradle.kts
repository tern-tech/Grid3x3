plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "io.github.tern_tech.grid3x3"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "io.github.tern_tech.grid3x3"
        minSdk = 24
        targetSdk = 37
        versionCode = 3
        versionName = "0.2.1"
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
