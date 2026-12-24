plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.doan24_thu7"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.doan24_thu7"
        minSdk = 26
        targetSdk = 37
        versionCode = 14
        versionName = "8.0-Assistant"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Optional isolated demo for devices that already run a differently signed APK.
    val previewInstall = providers.gradleProperty("previewInstall").orNull == "true"
    defaultConfig.manifestPlaceholders["appLabel"] = "@string/app_name"
    buildTypes {
        debug {
            if (previewInstall) {
                applicationIdSuffix = ".preview"
                manifestPlaceholders["appLabel"] = "Sổ Công Nợ AI 8.0"
            }
        }
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    // Smaller per-device packages, while retaining a universal APK for easy classroom installation.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            isUniversalApk = true
        }
    }
}

dependencies {
    implementation(project(":ocr-engine"))
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.24.3")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.6.1")
    implementation("com.google.zxing:core:3.5.3")
    androidTestImplementation("com.google.zxing:core:3.5.3")
    androidTestImplementation("androidx.test.espresso:espresso-intents:3.7.0")
    testImplementation("org.json:json:20240303")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
