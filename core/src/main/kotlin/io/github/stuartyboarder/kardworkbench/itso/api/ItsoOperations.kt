package io.github.stuartyboarder.kardworkbench.itso.api

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoOperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory

fun ItsoOperations(
    log: CardLog,
    mode: () -> ReaderMode = { ReaderMode.SIMULATED },
): ItsoOperations =
    ItsoOperationsAdapter(
        log = log,
        readerManager = ReaderManagerFactory.readerManager(log, mode),
    )

interface ItsoOperations {
    fun readShellCmd2(): ReadItsoShellResult

    fun readShellCmd7(): ReadItsoShellResult
}
