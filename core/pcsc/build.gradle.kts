plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.jacoco)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xadd-modules=java.smartcardio")
    }
}

dependencies {
    implementation(project(":core:core"))
    implementation(libs.bundles.logging)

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
