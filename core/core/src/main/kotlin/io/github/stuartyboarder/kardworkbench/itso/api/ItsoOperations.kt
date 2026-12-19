package io.github.stuartyboarder.kardworkbench.itso.api

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoOperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory
import io.github.stuartyboarder.kardworkbench.reader.internal.UnavailableReaderManager

fun ItsoOperations(
    log: CardLog,
    mode: () -> ReaderMode = { ReaderMode.SIMULATED },
    readerManager: ReaderManager? = null,
): ItsoOperations =
    ItsoOperationsAdapter(
        log = log,
        readerManager = ReaderManagerFactory.readerManager(log, mode, real = readerManager ?: UnavailableReaderManager),
    )

interface ItsoOperations {
    fun readShellCmd2(): ReadItsoShellResult

    fun readShellCmd7(): ReadItsoShellResult
}
