plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.stuartyboarder.kardworkbench.core.android"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        minSdk = 24
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            ndk {
                // Bundles native symbol tables from Skiko/AndroidX into the .aab
                debugSymbolLevel = "FULL"
            }
        }
    }
}

dependencies {
    api(project(":core:core"))
    implementation(libs.bundles.logging)

    testImplementation(libs.bundles.testing)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

tasks.matching { it.name == "createDebugUnitTestCoverageReport" }.configureEach {
    onlyIf { !fileTree("src/test").isEmpty }
}
