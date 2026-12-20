plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val releaseVersion = project.version.toString()
val releaseVersionParts = releaseVersion.split(".").map(String::toInt)
require(releaseVersionParts.size == 3) { "Version must be X.Y.Z but was '$releaseVersion'" }
val releaseVersionCode =
    releaseVersionParts[0] * 10_000 + releaseVersionParts[1] * 100 + releaseVersionParts[2]

fun signingValue(
    name: String,
    default: String,
): String = providers.environmentVariable(name).orNull?.takeIf { it.isNotBlank() } ?: default

android {
    namespace = "io.github.stuartyboarder.kardworkbench.androidapp"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "io.github.stuartyboarder.kardworkbench.androidapp"
        minSdk = 24
        targetSdk = 37
        versionCode = releaseVersionCode
        versionName = releaseVersion
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file(signingValue("ANDROID_KEYSTORE_PATH", "app/android/release-signing.jks"))
            storePassword = signingValue("ANDROID_KEYSTORE_PASSWORD", "kardworkbench")
            keyAlias = signingValue("ANDROID_KEY_ALIAS", "kardworkbench")
            keyPassword = signingValue("ANDROID_KEY_PASSWORD", "kardworkbench")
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
            // Uses a stable committed keystore by default so release APKs remain
            // upgradable across CI runs. Provide ANDROID_KEYSTORE_* secrets/env vars
            // to use a real release key instead.
            signingConfig = signingConfigs.getByName("release")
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
