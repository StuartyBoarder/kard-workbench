package io.github.stuartyboarder.kardworkbench.ui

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
}
