import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val ironPulseVersionCode = providers.gradleProperty("ironPulse.versionCode").get().toInt()
val ironPulseVersionName = providers.gradleProperty("ironPulse.versionName").get()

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
        versionCode = ironPulseVersionCode
        versionName = ironPulseVersionName
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

val releaseOutputDirectory = layout.buildDirectory.dir("outputs/apk/release")
val destFileProvider = layout.buildDirectory.file("outputs/apk/release/IronPulse-v$ironPulseVersionName.apk")

tasks.register("renameReleaseApk") {
    val outputDirectoryProvider = releaseOutputDirectory
    val dstProvider = destFileProvider
    doLast {
        val outputDirectory = outputDirectoryProvider.get().asFile
        val src = listOf(
            outputDirectory.resolve("androidApp-release.apk"),
            outputDirectory.resolve("androidApp-release-unsigned.apk")
        ).firstOrNull { it.exists() }
        val dst = dstProvider.get().asFile
        if (src != null) {
            src.copyTo(dst, overwrite = true)
            println("APK copied and renamed to: ${dst.absolutePath}")
        } else {
            println("Warning: Release APK not found in ${outputDirectory.absolutePath}")
        }
    }
}

tasks.configureEach {
    if (name == "assembleRelease") {
        finalizedBy("renameReleaseApk")
    }
}
