package io.github.stuartyboarder.kardworkbench.ui

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class StoredApdu(
    val name: String,
    val cla: String,
    val ins: String,
    val p1: String,
    val p2: String,
    val lc: String? = null,
    val data: String? = null,
    val le: String? = null,
)

fun File.readStoredApduList(): List<StoredApdu> {
    if (!isFile) return emptyList()
    return Json.decodeFromString(readText())
}
