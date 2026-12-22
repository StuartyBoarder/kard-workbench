plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val releaseVersion = project.version.toString()
val releaseVersionParts = releaseVersion.split(".").map(String::toInt)
require(releaseVersionParts.size == 3) { "Version must be X.Y.Z but was '$releaseVersion'" }
val releaseVersionCode =
    releaseVersionParts[0] * 10_000 + releaseVersionParts[1] * 100 + releaseVersionParts[2]
val releaseKeystorePath = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull?.takeIf { it.isNotBlank() }

android {
    namespace = "io.github.stuartyboarder.kardworkbench.app.android"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "io.github.stuartyboarder.kardworkbench.app.android"
        minSdk = 24
        targetSdk = 37
        versionCode = releaseVersionCode
        versionName = releaseVersion
    }

    signingConfigs {
        if (releaseKeystorePath != null) {
            create("release") {
                storeFile = rootProject.file(releaseKeystorePath)
                storePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").get()
            }
        }
    }

    buildFeatures {
        compose = true
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            // Signed when ANDROID_KEYSTORE_* env vars are provided (release CI).
            // Without them the APK is unsigned; local/PR builds still assemble.
            if (releaseKeystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/INDEX.LIST"
            excludes += "META-INF/DEPENDENCIES"
        }
    }
}

dependencies {
    implementation(project(":core:core"))
    implementation(project(":core:android"))
    implementation(project(":app:common"))
    implementation(libs.bundles.android)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.bundles.testing)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

tasks.matching { it.name == "createDebugUnitTestCoverageReport" }.configureEach {
    onlyIf { !fileTree("src/test").isEmpty }
}

tasks.configureEach {
    if (name.contains("AarMetadata")) {
        enabled = false
    }
}
