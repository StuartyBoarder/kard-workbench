package io.github.stuartyboarder.kardworkbench.script.api

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.iso7816.api.Iso7816Operations
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory
import io.github.stuartyboarder.kardworkbench.reader.internal.UnavailableReaderManager
import io.github.stuartyboarder.kardworkbench.script.internal.ScriptOperationsAdapter

fun ScriptOperations(
    iso7816Operations: Iso7816Operations,
    log: CardLog,
    mode: () -> ReaderMode = { ReaderMode.SIMULATED },
    readerManager: ReaderManager? = null,
): ScriptOperations =
    ScriptOperationsAdapter(
        iso7816Operations = iso7816Operations,
        log = log,
        readerManager = ReaderManagerFactory.readerManager(log, mode, real = readerManager ?: UnavailableReaderManager),
    )

interface ScriptOperations {
    val currentLine: String

    fun loadScript(path: String): LoadScriptResult

    fun executeScript(): ScriptRunResult

    fun stepScript(): ScriptRunResult
}
