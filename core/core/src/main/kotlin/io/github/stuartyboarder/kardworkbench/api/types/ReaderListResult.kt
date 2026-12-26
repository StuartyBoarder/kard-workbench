package io.github.stuartyboarder.kardworkbench.api.types

sealed interface ReaderListResult {
    data class Success(
        val readers: List<String>,
    ) : ReaderListResult

    data object Unavailable : ReaderListResult

    data object NfcDisabled : ReaderListResult

    data object NfcNotSupported : ReaderListResult
}
