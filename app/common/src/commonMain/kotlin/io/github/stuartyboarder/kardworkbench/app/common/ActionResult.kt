package io.github.stuartyboarder.kardworkbench.app.common

import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult

sealed interface ActionResult {
    data object None : ActionResult

    data object RecordNumberReset : ActionResult

    data object RecordNumberIncremented : ActionResult

    data object LogCleared : ActionResult

    data class ScriptLoaded(
        val path: String,
        val line: String,
    ) : ActionResult

    data class ScriptLineChanged(
        val line: String,
    ) : ActionResult

    data class ItsoShellResultLoaded(
        val result: ReadItsoShellResult.Success,
    ) : ActionResult

    data class EmvCardResultLoaded(
        val result: ReadEmvCardResult.Success,
    ) : ActionResult
}
