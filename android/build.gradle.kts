plugins {
    alias(libs.plugins.android.library)
    id("jacoco")
}

repositories {
    google()
    mavenCentral()
}

android {
    namespace = "io.github.stuartyboarder.kardworkbench.android"
    compileSdk = 36

    defaultConfig {
        minSdk = 24
    }
}

dependencies {
    implementation(project(":core"))

    testImplementation(libs.bundles.testing)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
