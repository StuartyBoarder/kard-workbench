package io.github.stuartyboarder.kardworkbench.emv.api

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.emv.internal.EmvOperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.LoggingReaderManager

fun EmvOperations(
    log: CardLog,
    readerManager: ReaderManager,
): EmvOperations =
    EmvOperationsAdapter(
        log = log,
        readerManager = LoggingReaderManager(readerManager, log),
    )

interface EmvOperations {
    fun readCard(): ReadEmvCardResult
}
