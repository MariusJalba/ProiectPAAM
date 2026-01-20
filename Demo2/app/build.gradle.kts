plugins {
        alias(libs.plugins.android.application)
        alias(libs.plugins.kotlin.android)
        alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.demo2"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.demo2"
        minSdk = 34
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        minSdk = 33

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    defaultConfig {
        ndk {
            abiFilters += setOf("arm64-v8a", "armeabi-v7a")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    // Enable Compose
    buildFeatures {
        compose = true
    }
    externalNativeBuild {
        cmake {
            version = "3.22.2" // or higher
        }
    }
    packaging {
        jniLibs {
            excludes += setOf("lib/**/libwhisper.so")

            // Pick your whisperLib version
            pickFirsts += setOf(
                "lib/arm64-v8a/libwhisper.so",
                "lib/armeabi-v7a/libwhisper.so",
                "lib/arm64-v8a/libomp.so",
                "lib/armeabi-v7a/libomp.so",
                "lib/arm64-v8a/libggml_whisper.so",
                "lib/armeabi-v7a/libggml_whisper.so",
                "lib/arm64-v8a/libggml-base.so",
                "lib/armeabi-v7a/libggml-base.so",
                "lib/arm64-v8a/libggml-cpu.so",
                "lib/armeabi-v7a/libggml-cpu.so"
            )
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.material)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3.android)
    implementation(project(":llama"))
    implementation(project(":whisperLib"))
    implementation (libs.okhttp3.okhttp)
    implementation(libs.microsoft.onnxruntime.android)
    implementation(libs.androidx.work.runtime.ktx)
    debugImplementation(libs.androidx.ui.tooling)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    implementation(libs.androidx.work.runtime.ktx.v290)

}
