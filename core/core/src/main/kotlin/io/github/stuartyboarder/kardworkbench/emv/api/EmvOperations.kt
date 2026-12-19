package io.github.stuartyboarder.kardworkbench.emv.api

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.emv.internal.EmvOperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory
import io.github.stuartyboarder.kardworkbench.reader.internal.UnavailableReaderManager

fun EmvOperations(
    log: CardLog,
    mode: () -> ReaderMode = { ReaderMode.SIMULATED },
    readerManager: ReaderManager? = null,
): EmvOperations =
    EmvOperationsAdapter(
        log = log,
        readerManager = ReaderManagerFactory.readerManager(log, mode, real = readerManager ?: UnavailableReaderManager),
    )

interface EmvOperations {
    fun readCard(): ReadEmvCardResult
}
