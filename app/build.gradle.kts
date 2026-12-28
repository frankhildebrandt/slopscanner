plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.hildebrandt.slopscanner"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.hildebrandt.slopscanner"
        minSdk = 31
        targetSdk = 37
        versionCode = 6
        versionName = "0.7.0"
        ndk { abiFilters += "arm64-v8a" }
    }

    buildTypes {
        release { signingConfig = signingConfigs.getByName("debug") }
    }

    buildFeatures { compose = true }

    androidResources { generateLocaleConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.compose)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.core)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.compose.material3)
    implementation(libs.coroutines.play.services)
    implementation(libs.datetime)
    implementation(libs.litertlm)
    implementation(libs.okio)
    implementation(libs.play.services.location)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.coroutines.test)
}
