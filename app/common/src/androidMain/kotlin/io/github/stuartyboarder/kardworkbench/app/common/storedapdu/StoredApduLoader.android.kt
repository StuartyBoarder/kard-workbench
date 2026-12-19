package io.github.stuartyboarder.kardworkbench.app.common.storedapdu

import java.io.File

// Set once in your Android Application/MainActivity (e.g. AndroidStorage.filesDir = applicationContext.filesDir)
object AndroidStorage {
    var filesDir: File? = null
}

actual fun readUserOverrideApduJson(): String? {
    val dir = AndroidStorage.filesDir ?: return null
    return File(dir, "apdu.json")
        .takeIf(File::isFile)
        ?.readText()
}
