plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

val major = 0
val minor = 1
val correction = 0

// The date of the commit, so that two builds of one commit are equal.
val builtAt: Provider<String> = providers.exec { commandLine("git", "log", "-1", "--format=%ct") }
    .standardOutput.asText.map { it.trim() }

android {
    namespace = "io.github.azimamdan.lilytv"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        // LilyTV Test. The final app ID comes with release signing, build step 6.
        applicationId = "io.github.azimamdan.lilytv.test"
        minSdk = 29
        targetSdk = 36
        versionCode = major * 10000 + minor * 100 + correction
        versionName = "$major.$minor.$correction"
        buildConfigField("long", "BUILT_AT", "${builtAt.get()}L")
    }

    buildFeatures.buildConfig = true

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        warningsAsErrors = true
        // These fail when somebody else publishes a version, not when this code changes.
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable", "OldTargetApi")
        // It wants rules for Android 10 and 11, where allowBackup="false" already stops each backup.
        disable += "DataExtractionRules"
    }

    testOptions.unitTests.isIncludeAndroidResources = true
}

kotlin.compilerOptions.allWarningsAsErrors = true

roborazzi.outputDir = file("src/test/screenshots")

dependencies {
    implementation(libs.activity.compose)
    implementation(libs.compose.foundation)

    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
}

tasks.register("verify") {
    group = "verification"
    description = "Lint, logic tests, screenshot and focus tests, and a release build without the key."
    dependsOn("lintRelease", "verifyRoborazziDebug", "assembleRelease")
}
