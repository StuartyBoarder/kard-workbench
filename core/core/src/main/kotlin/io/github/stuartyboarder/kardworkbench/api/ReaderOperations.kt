package io.github.stuartyboarder.kardworkbench.api

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.internal.ReaderOperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.LoggingReaderManager

fun ReaderOperations(
    log: CardLog,
    readerManager: ReaderManager,
): ReaderOperations =
    ReaderOperationsAdapter(
        LoggingReaderManager(readerManager, log),
    )

interface ReaderOperations {
    val readerList: List<String>

    val readerWithCard: String?

    fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ): CardConnectionResult
}
