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

include(":core:core")
include(":core:pcsc")
include(":core:android")
include(":app:android")
include(":app:desktop")
include(":app:common")
