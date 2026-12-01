package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16

internal sealed interface IpeTyp16ParseResult {
    data class Success(
        val ipe: IpeTyp16,
    ) : IpeTyp16ParseResult

    data class Failure(
        val reason: IpeParseFailureReason,
        val detail: String,
    ) : IpeTyp16ParseResult
}
