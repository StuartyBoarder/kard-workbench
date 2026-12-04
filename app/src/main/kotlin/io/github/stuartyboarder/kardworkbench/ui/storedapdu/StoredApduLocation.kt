package io.github.stuartyboarder.kardworkbench.ui.storedapdu

import java.io.File

internal const val COMPOSE_RESOURCES_DIR_PROPERTY = "compose.application.resources.dir"

private const val USER_OVERRIDE_PATH = ".kardworkbench/apdu.json"
private const val BUNDLED_APDU_PATH = "data/apdu.json"

internal fun resolveStoredApduFile(
    userHome: File = System.getProperty("user.home")?.let(::File) ?: File("."),
    composeResourcesDir: String? = System.getProperty(COMPOSE_RESOURCES_DIR_PROPERTY),
): File? {
    File(userHome, USER_OVERRIDE_PATH).takeIf(File::isFile)?.let { return it }

    return composeResourcesDir
        ?.takeIf(String::isNotBlank)
        ?.let { File(it, BUNDLED_APDU_PATH) }
}
