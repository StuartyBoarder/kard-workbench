package io.github.stuartyboarder.kardworkbench.app.common.storedapdu

import java.io.File

private const val USER_OVERRIDE_PATH = ".kardworkbench/apdu.json"

actual fun readUserOverrideApduJson(): String? {
    val userHome = System.getProperty("user.home")?.let(::File) ?: File(".")
    return File(userHome, USER_OVERRIDE_PATH)
        .takeIf(File::isFile)
        ?.readText()
}
