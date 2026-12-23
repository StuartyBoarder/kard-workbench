package io.github.stuartyboarder.kardworkbench.itso.api

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoOperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.LoggingReaderManager

fun ItsoOperations(
    log: CardLog,
    readerManager: ReaderManager,
): ItsoOperations =
    ItsoOperationsAdapter(
        log = log,
        readerManager = LoggingReaderManager(readerManager, log),
    )

interface ItsoOperations {
    fun readShellCmd2(): ReadItsoShellResult

    fun readShellCmd7(): ReadItsoShellResult
}
