package io.github.stuartyboarder.kardworkbench.ui.storedapdu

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

fun File.readStoredApduList(): ReadStoredApduListResult {
    if (!isFile) return ReadStoredApduListResult.Success(emptyList())
    return runCatching {
        ReadStoredApduListResult.Success(Json.decodeFromString<List<StoredApdu>>(readText()))
    }.getOrElse(::failure)
}

private fun failure(e: Throwable) = ReadStoredApduListResult.Failure(e.message ?: "Error reading stored APDUs")
