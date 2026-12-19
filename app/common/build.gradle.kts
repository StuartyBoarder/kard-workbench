plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    kotlin("plugin.serialization")
}

kotlin {
    android {
        namespace = "io.github.stuartyboarder.kardworkbench.common"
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
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.compose.components.resources)
            api(libs.kotlinx.collections.immutable)
            implementation(libs.kotlinx.serialization.json)
            implementation(project(":core:core"))
        }
        androidMain.dependencies {
            implementation(libs.compose.ui.tooling)
        }
        commonTest.dependencies {
            implementation(libs.bundles.testing)
            implementation(libs.compose.ui.test)
            runtimeOnly(libs.junit.platform.launcher)
        }
    }
}

dependencies {
    "androidRuntimeClasspath"(libs.compose.ui.tooling)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

tasks.withType<Test>().configureEach {
//    useJUnitPlatform()
//    jvmArgs("--enable-native-access=ALL-UNNAMED")
    systemProperty("java.awt.headless", "true")
//    systemProperty("kardWorkbench.expectedVersion", project.version.toString())
}
