pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS) // Or PREFER_SETTINGS if subprojects declare their own
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Kard Workbench"

include(":core", ":pcsc", ":android", ":android-app", ":app")
include(":common")
