plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.jacoco)
}

kotlin {
    android {
        namespace = "io.github.stuartyboarder.kardworkbench.app.common"
        compileSdk {
            version =
                release(37) {
                    minorApiLevel = 2
                }
        }
        minSdk = 24
        androidResources {
            enable = true
        }
        withHostTest {}
    }
    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            api(libs.bundles.compose)
            api(libs.kotlinx.collections.immutable)
            implementation(libs.aboutlibraries.compose)
            implementation(libs.kotlinx.serialization.json)
            implementation(project(":core:core"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.bundles.testing)
            implementation(libs.compose.ui.test)
        }

        getByName("desktopTest") {
            dependencies {
                runtimeOnly(libs.junit.platform.launcher)
            }
        }
    }
}

compose.resources {
    // The desktop app reads the shared strings too.
    publicResClass = true
}

dependencies {
    "androidRuntimeClasspath"(libs.compose.ui.tooling)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    // Skiko loads its native library via System.load.
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    systemProperty("java.awt.headless", "true")
}

tasks.register<JacocoReport>("jacocoTestReport") {
    description = "Generates the JaCoCo test coverage report"
    dependsOn(tasks.named("desktopTest"))
    reports {
        xml.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/test/jacocoTestReport.xml"))
    }
    sourceDirectories.setFrom(
        files("src/commonMain/kotlin", "src/desktopMain/kotlin"),
    )
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("classes/kotlin/desktop/main")) {
            exclude("**/generated/**")
        },
    )
    executionData.setFrom(
        layout.buildDirectory.file("jacoco/desktopTest.exec"),
    )
}
