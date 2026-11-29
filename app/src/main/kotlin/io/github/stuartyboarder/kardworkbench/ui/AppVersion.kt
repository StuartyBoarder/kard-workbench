package io.github.stuartyboarder.kardworkbench.ui

import java.util.Properties

object AppVersion {
    val current: String by lazy {
        val stream =
            AppVersion::class.java.classLoader.getResourceAsStream("kard-workbench-version.properties")
                ?: error("Version resource is missing from the application classpath")
        val properties =
            stream.use { input ->
                Properties().apply { load(input) }
            }
        properties.getProperty("version")
            ?: error("Version resource does not define 'version'")
    }
}
