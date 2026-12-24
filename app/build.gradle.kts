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
        versionCode = 2
        versionName = "0.5.0"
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
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.commonmark)
    implementation(libs.commonmark.tables)
    implementation(libs.compose.material3)
    implementation(libs.coroutines.play.services)
    implementation(libs.litertlm)
    implementation(libs.mlkit.document.scanner)
    implementation(libs.mlkit.text)

    testImplementation(libs.junit)
}
