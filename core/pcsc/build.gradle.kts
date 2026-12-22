plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.java.library)
    alias(libs.plugins.jacoco)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xadd-modules=java.smartcardio")
    }
}

dependencies {
    api(project(":core:core"))
    implementation(libs.bundles.logging)

    testImplementation(libs.bundles.testing)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
    // MockK/Byte Buddy still use sun.misc.Unsafe and append to the bootstrap classpath.
    jvmArgs("--sun-misc-unsafe-memory-access=allow", "-Xshare:off")
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
    }
}
