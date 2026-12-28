plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Crash reporting needs a Firebase config file, which is not committed.
// Without it the app still builds and runs, with crash reporting unavailable.
if (file("google-services.json").exists()) {
    apply(
        plugin =
            libs.plugins.google.services
                .get()
                .pluginId,
    )
    apply(
        plugin =
            libs.plugins.firebase.crashlytics
                .get()
                .pluginId,
    )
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
        buildConfig = true
    }

    sourceSets["main"].assets.directories.add("build/generated/about-assets")

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Signed when ANDROID_KEYSTORE_* env vars are provided (release CI).
            // Without them the APK is unsigned; local/PR builds still assemble.
            if (releaseKeystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    packaging {
        // Ships prebuilt and already stripped; skips the "Unable to strip" notice.
        jniLibs {
            keepDebugSymbols += "**/libandroidx.graphics.path.so"
        }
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
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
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

val generatedAboutAssets = layout.buildDirectory.dir("generated/about-assets")

val copyAboutAssets =
    tasks.register<Copy>("copyAboutAssets") {
        description = "Copies the app license and generated dependency metadata for the About dialog."
        from(rootProject.file("LICENSE"))
        from(
            project(":app:desktop").layout.buildDirectory.file(
                "generated/about-resources/aboutlibraries.json",
            ),
        )
        into(generatedAboutAssets)
        rename("LICENSE", "kard-workbench-license.txt")
        dependsOn(":app:desktop:exportLibraryDefinitions")
    }

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn(copyAboutAssets)
}

tasks.configureEach {
    if (name.contains("AarMetadata")) {
        enabled = false
    }
}
