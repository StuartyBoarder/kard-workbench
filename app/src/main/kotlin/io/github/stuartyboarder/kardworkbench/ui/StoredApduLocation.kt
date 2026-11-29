package io.github.stuartyboarder.kardworkbench.ui

import java.io.File

internal const val COMPOSE_RESOURCES_DIR_PROPERTY = "compose.application.resources.dir"

private const val USER_OVERRIDE_PATH = ".kardworkbench/apdu.json"
private const val BUNDLED_APDU_PATH = "data/apdu.json"
private const val SOURCE_APDU_PATH = "appResources/common/data/apdu.json"

internal fun resolveStoredApduFile(
    userHome: File = System.getProperty("user.home")?.let(::File) ?: File("."),
    composeResourcesDir: String? = System.getProperty(COMPOSE_RESOURCES_DIR_PROPERTY),
    workingDir: File = File("."),
): File {
    File(userHome, USER_OVERRIDE_PATH).takeIf { it.isFile }?.let { return it }

    composeResourcesDir?.takeIf { it.isNotBlank() }?.let { return File(it, BUNDLED_APDU_PATH) }

    File(workingDir, SOURCE_APDU_PATH).takeIf { it.isFile }?.let { return it }

    return File(workingDir, BUNDLED_APDU_PATH)
}
