package io.github.stuartyboarder.kardworkbench.emv.api

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.emv.internal.EmvOperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory

fun EmvOperations(
    log: CardLog,
    mode: () -> ReaderMode = { ReaderMode.SIMULATED },
): EmvOperations =
    EmvOperationsAdapter(
        log = log,
        readerManager = ReaderManagerFactory.readerManager(log, mode),
    )

interface EmvOperations {
    fun readCard(): ReadEmvCardResult
}
