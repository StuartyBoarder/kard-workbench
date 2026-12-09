plugins {
    id("jacoco")
    id("org.jetbrains.kotlin.jvm")
    kotlin("plugin.serialization")
}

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
    // The public API exposes kotlinx-datetime, kotlinx-serialization and bytestring
    // types, so consumers need them on their compile classpath.
    api(libs.kotlinx.datetime)
    api(libs.kotlinx.serialization.core)
    api(libs.kotlinx.io.bytestring)

    implementation(libs.kotlinx.serialization.json)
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
