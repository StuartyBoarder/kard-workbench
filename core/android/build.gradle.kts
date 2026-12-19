plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.jacoco)
}

android {
    namespace = "io.github.stuartyboarder.kardworkbench.core.android"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        minSdk = 24
    }
}

dependencies {
    implementation(project(":core:core"))
    implementation(libs.bundles.logging)

    testImplementation(libs.bundles.testing)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
