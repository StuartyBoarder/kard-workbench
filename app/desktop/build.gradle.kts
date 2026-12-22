import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.about.libraries)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.jacoco)
}

dependencies {
    implementation(project(":core:core"))
    implementation(project(":core:pcsc"))
    implementation(project(":app:common"))
    implementation(libs.aboutlibraries.compose)

    testImplementation(libs.bundles.testing)
    testImplementation(libs.compose.ui.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// AppImage is tied to the current OS. On macOS Compose would also register
// notarizeAppImage, but AppImage cannot be notarized.
val isMacOs = System.getProperty("os.name").contains("Mac", ignoreCase = true)
val desktopTargetFormats =
    buildList {
        add(TargetFormat.Dmg)
        add(TargetFormat.Exe)
        add(TargetFormat.Deb)
        if (!isMacOs) add(TargetFormat.AppImage)
    }

compose.desktop {
    application {
        mainClass = "io.github.stuartyboarder.kardworkbench.ui.MainKt"

        // Skiko (Compose's native graphics library) calls System.load from an
        // unnamed module. JDK 22+ requires explicit native access for this.
        jvmArgs(
            "--enable-native-access=ALL-UNNAMED",
        )

        nativeDistributions {
            packageName = "KardWorkbench"
            packageVersion = project.version.toString()
            appResourcesRootDir.set(layout.projectDirectory.dir("appResources"))

            // java.smartcardio is not in Compose's default jlink module set.
            modules("java.smartcardio")

            targetFormats(*desktopTargetFormats.toTypedArray())

            macOS {
                bundleID = "io.github.stuartyboarder.kardworkbench"
            }
        }
    }
}

val generatedVersionResources = layout.buildDirectory.dir("generated/version-resources")
val versionResource = generatedVersionResources.map { it.file("kard-workbench-version.properties") }

val writeVersionResource =
    tasks.register("writeVersionResource") {
        description = "Writes the project version to a resource file for use in About dialog."
        inputs.property("version", project.version)
        outputs.file(versionResource)
        doLast {
            versionResource.get().asFile.apply {
                parentFile.mkdirs()
                writeText("version=${project.version}\n")
            }
        }
    }

val generatedAboutResources = layout.buildDirectory.dir("generated/about-resources")

val copyAppLicense =
    tasks.register<Copy>("copyAppLicense") {
        description = "Copies the project LICENCE to a resource file for use in About dialog."
        from(rootProject.file("LICENSE"))
        into(generatedAboutResources)
        rename("LICENSE", "kard-workbench-license.txt")
    }

aboutLibraries {
    export {
        outputFile = generatedAboutResources.map { it.file("aboutlibraries.json") }
        prettyPrint = true
    }
    library {
        duplicationMode = com.mikepenz.aboutlibraries.plugin.DuplicateMode.MERGE
    }
}

sourceSets.main {
    resources.srcDir(generatedAboutResources)
    resources.srcDir(generatedVersionResources)
}

tasks.named("processResources") {
    dependsOn("exportLibraryDefinitions", copyAppLicense, writeVersionResource)
}

tasks.test {
    useJUnitPlatform()
    jvmArgs(
        "--enable-native-access=ALL-UNNAMED",
        // MockK/Byte Buddy still use sun.misc.Unsafe and append to the bootstrap classpath.
        "--sun-misc-unsafe-memory-access=allow",
        "-Xshare:off",
    )
    systemProperty("java.awt.headless", "true")
    systemProperty("kardWorkbench.expectedVersion", project.version.toString())
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
    }
}

tasks.withType<JavaExec>().configureEach {
    systemProperty("kardWorkbench.logLevel", "DEBUG")
}
