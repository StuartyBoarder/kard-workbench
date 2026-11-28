package io.github.stuartyboarder.kardworkbench.ui

sealed interface ReadStoredApduListResult {
    data class Success(
        val apdus: List<StoredApdu>,
    ) : ReadStoredApduListResult

    data class Failure(
        val error: String,
    ) : ReadStoredApduListResult
}
