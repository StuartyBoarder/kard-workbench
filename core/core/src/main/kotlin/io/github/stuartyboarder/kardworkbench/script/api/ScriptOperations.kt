package io.github.stuartyboarder.kardworkbench.script.api

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.iso7816.api.Iso7816Operations
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.LoggingReaderManager
import io.github.stuartyboarder.kardworkbench.script.internal.ScriptOperationsAdapter

fun ScriptOperations(
    iso7816Operations: Iso7816Operations,
    log: CardLog,
    readerManager: ReaderManager,
): ScriptOperations =
    ScriptOperationsAdapter(
        iso7816Operations = iso7816Operations,
        log = log,
        readerManager = LoggingReaderManager(readerManager, log),
    )

interface ScriptOperations {
    val currentLine: String

    fun loadScript(path: String): LoadScriptResult

    fun executeScript(): ScriptRunResult

    fun stepScript(): ScriptRunResult
}
