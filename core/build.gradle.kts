import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.swiftexport.ExperimentalSwiftExportDsl

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "io.hildebrandt.slopscanner.core"
        compileSdk {
            version = release(37) { minorApiLevel = 2 }
        }
        minSdk = 31
        compilerOptions { jvmTarget = JvmTarget.JVM_17 }
        withHostTest {}
    }
    iosArm64()
    iosSimulatorArm64()

    export {
        @OptIn(ExperimentalSwiftExportDsl::class)
        swift {
            moduleName = "ScannerCore"
            rootPackage = "io.hildebrandt.slopscanner"
            xcodeIntegration()
        }
    }

    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.okio)
            implementation(libs.commonmark)
            implementation(libs.commonmark.tables)
            implementation(libs.coroutines.core)
            implementation(libs.datetime)
            implementation(libs.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.coroutines.test)
            implementation(libs.kotlin.test)
        }
        matching { it.name.startsWith("ios") }.configureEach {
            languageSettings.optIn("kotlinx.cinterop.ExperimentalForeignApi")
            languageSettings.optIn("kotlinx.cinterop.BetaInteropApi")
        }
        androidMain.dependencies {
            implementation(libs.androidx.core)
            implementation(libs.coroutines.play.services)
            implementation(libs.mlkit.barcode)
            implementation(libs.mlkit.text)
        }
    }
}
