plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "cl.inacap.condominioiot"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.inacap.condominioiot"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.volley)
    implementation(libs.lottie)
}
