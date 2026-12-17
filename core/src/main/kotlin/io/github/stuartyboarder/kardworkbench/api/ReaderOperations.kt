package io.github.stuartyboarder.kardworkbench.api

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.internal.ReaderOperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory
import io.github.stuartyboarder.kardworkbench.reader.internal.UnavailableReaderManager

fun ReaderOperations(
    log: CardLog,
    mode: () -> ReaderMode = { ReaderMode.SIMULATED },
    readerManager: ReaderManager? = null,
): ReaderOperations =
    ReaderOperationsAdapter(
        ReaderManagerFactory.readerManager(log, mode, real = readerManager ?: UnavailableReaderManager),
    )

interface ReaderOperations {
    val readerList: List<String>

    val readerWithCard: String?

    fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ): CardConnectionResult
}
