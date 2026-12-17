pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "Kard Workbench"

include(":core", ":pcsc", ":android", ":android-app", ":app")
