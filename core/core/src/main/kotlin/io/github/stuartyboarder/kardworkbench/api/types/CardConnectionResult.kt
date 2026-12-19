package io.github.stuartyboarder.kardworkbench.api.types

sealed interface CardConnectionResult {
    data class Connected(
        val atr: String,
    ) : CardConnectionResult

    data class NoCardPresent(
        val reader: String,
    ) : CardConnectionResult

    data object NotConnected : CardConnectionResult
}
