import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(projects.shared)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

android {
    namespace = "com.example.gym"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.example.gym"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 2
        versionName = "1.0.1"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

val apkFileProvider = layout.buildDirectory.file("outputs/apk/release/androidApp-release.apk")
val destFileProvider = layout.buildDirectory.file("outputs/apk/release/IronPulse-v1.0.1.apk")

tasks.register("renameReleaseApk") {
    val srcProvider = apkFileProvider
    val dstProvider = destFileProvider
    doLast {
        val src = srcProvider.get().asFile
        val dst = dstProvider.get().asFile
        if (src.exists()) {
            src.copyTo(dst, overwrite = true)
            println("APK copied and renamed to: ${dst.absolutePath}")
        } else {
            println("Warning: Release APK not found at ${src.absolutePath}")
        }
    }
}

tasks.configureEach {
    if (name == "assembleRelease") {
        finalizedBy("renameReleaseApk")
    }
}