package io.github.stuartyboarder.kardworkbench.emv.api

import com.github.devnied.emvnfccard.model.EmvCard
import kotlinx.serialization.Serializable

sealed interface ReadEmvCardResult {
    @Serializable
    data class Success(
        @Serializable(with = EmvCardSerializer::class)
        val card: EmvCard,
    ) : ReadEmvCardResult

    data class Failure(
        val error: String,
    ) : ReadEmvCardResult
}
