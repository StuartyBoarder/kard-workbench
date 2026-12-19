package io.github.stuartyboarder.kardworkbench.emv.api

import kotlinx.serialization.Serializable

sealed interface ReadEmvCardResult {
    @Serializable
    data class Success(
        val card: EmvCardSummary,
    ) : ReadEmvCardResult

    data class Failure(
        val error: String,
    ) : ReadEmvCardResult

    data object NotConnected : ReadEmvCardResult
}
