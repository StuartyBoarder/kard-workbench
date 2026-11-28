package io.github.stuartyboarder.kardworkbench.emv.api

sealed interface ReadEmvCardResult {
    data object Success : ReadEmvCardResult

    data class Failure(
        val error: String,
    ) : ReadEmvCardResult
}
