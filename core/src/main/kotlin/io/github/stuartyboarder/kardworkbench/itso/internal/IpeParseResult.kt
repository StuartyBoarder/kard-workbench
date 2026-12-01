package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason

internal sealed interface IpeParseResult {
    data class Success(
        val ipe: IpeData,
    ) : IpeParseResult

    data class Failure(
        val reason: IpeParseFailureReason,
        val detail: String,
    ) : IpeParseResult
}
