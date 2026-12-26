package io.github.stuartyboarder.kardworkbench.api.types

sealed interface ReaderWithCardResult {
    data class Found(
        val reader: String,
    ) : ReaderWithCardResult

    data object NotFound : ReaderWithCardResult

    data class Unavailable(
        val reason: ReaderUnavailableReason,
    ) : ReaderWithCardResult
}
