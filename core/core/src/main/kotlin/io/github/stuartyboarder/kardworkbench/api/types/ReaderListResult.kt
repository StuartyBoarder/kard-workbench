package io.github.stuartyboarder.kardworkbench.api.types

sealed interface ReaderListResult {
    data class Success(
        val readers: List<String>,
    ) : ReaderListResult

    data class Unavailable(
        val reason: ReaderUnavailableReason,
    ) : ReaderListResult
}
