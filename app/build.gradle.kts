plugins {
    alias(libs.plugins.about.libraries)
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    kotlin("plugin.serialization")
}

group = "io.github.stuartyboarder.kardworkbench"
version = "1.0"

repositories {
    google()
    mavenCentral()
}

dependencies {
    implementation(project(":core"))
    implementation(libs.aboutlibraries.compose)
    implementation(libs.aboutlibraries.core)
    implementation(libs.kotlinx.serialization.json)

    // Note: compose.desktop.currentOs comes directly from the JetBrains Compose plugin
    implementation(compose.desktop.currentOs)
    implementation(libs.bundles.compose)

    testImplementation(libs.bundles.testing)
    testImplementation(libs.compose.ui.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

compose.desktop {
    application {
        mainClass = "io.github.stuartyboarder.kardworkbench.ui.MainKt"

        // Skiko (Compose's native graphics library) calls System.load from an
        // unnamed module. JDK 22+ requires explicit native access for this.
        // The appearance setting makes the native macOS title bar dark.
        jvmArgs(
            "--enable-native-access=ALL-UNNAMED",
            "-Dapple.awt.application.appearance=NSAppearanceNameDarkAqua",
        )
    }
}

val generatedAboutResources = layout.buildDirectory.dir("generated/about-resources")

val copyAppLicense =
    tasks.register<Copy>("copyAppLicense") {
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
}

tasks.named("processResources") {
    dependsOn("exportLibraryDefinitions", copyAppLicense)
}

tasks.test {
    useJUnitPlatform()
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}
