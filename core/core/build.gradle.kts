plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.jacoco)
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

    // TODO fork the lib and propose a fix
    constraints {
        implementation(libs.commons.lang3) {
            because("emvnfccard 3.2.0 pulls 3.17.0; 3.18.0 fixes CVE-2025-48924")
        }
    }

    testImplementation(libs.bundles.testing)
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
