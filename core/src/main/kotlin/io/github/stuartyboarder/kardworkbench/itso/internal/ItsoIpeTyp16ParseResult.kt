package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeTyp16

internal sealed interface ItsoIpeTyp16ParseResult {
    data class Success(
        val ipe: ItsoIpeTyp16,
    ) : ItsoIpeTyp16ParseResult

    data class Failure(
        val reason: ItsoIpeParseFailureReason,
        val detail: String,
    ) : ItsoIpeTyp16ParseResult
}
