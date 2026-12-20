plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.stuartyboarder.kardworkbench.androidapp"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "io.github.stuartyboarder.kardworkbench.androidapp"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = project.version.toString()
    }

    buildFeatures {
        compose = true
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            // Release APK is signed with the debug key so it can be installed
            // without an extra signing setup. Replace with a real release key
            // before distributing widely.
            signingConfig = signingConfigs.getByName("debug")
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
