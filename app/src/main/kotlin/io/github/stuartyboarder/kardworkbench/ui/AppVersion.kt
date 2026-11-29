package io.github.stuartyboarder.kardworkbench.ui

import java.util.Properties

object AppVersion {
    private const val RESOURCE_NAME = "kard-workbench-version.properties"
    private const val VERSION_KEY = "version"

    val current: String by lazy {
        val properties =
            checkNotNull(javaClass.classLoader.getResourceAsStream(RESOURCE_NAME)) {
                "Version resource is missing from the application classpath"
            }.use { input ->
                Properties().apply { load(input) }
            }

        checkNotNull(properties.getProperty(VERSION_KEY)) {
            "Version resource does not define '$VERSION_KEY'"
        }
    }
}
