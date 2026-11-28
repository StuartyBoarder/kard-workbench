plugins {
    id("jacoco")
    id("org.jetbrains.kotlin.jvm")
    kotlin("plugin.serialization")
}

group = "io.github.stuartyboarder.kardworkbench"
version = "1.0"

repositories {
    google()
    mavenCentral()
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xadd-modules=java.smartcardio")
    }
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.io.bytestring)
    implementation(libs.emvnfccard)
    implementation(libs.bundles.logging)

    constraints {
        implementation(libs.commons.lang3) {
            because("emvnfccard 3.2.0 pulls 3.17.0; 3.18.0 fixes CVE-2025-48924")
        }
    }

    testImplementation(libs.bundles.testing)
    testImplementation(libs.mockk)
    testImplementation(libs.konsist)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
    }
}
