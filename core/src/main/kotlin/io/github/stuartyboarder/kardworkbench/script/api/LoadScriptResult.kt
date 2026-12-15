package io.github.stuartyboarder.kardworkbench.script.api

sealed interface LoadScriptResult {
    data object Success : LoadScriptResult

    data class InvalidScript(
        val error: String,
    ) : LoadScriptResult

    data class Failure(
        val error: String,
    ) : LoadScriptResult
}
