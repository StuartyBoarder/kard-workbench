package io.github.stuartyboarder.kardworkbench.api

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.internal.ReaderOperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory

fun ReaderOperations(
    log: CardLog,
    mode: () -> ReaderMode = { ReaderMode.SIMULATED },
): ReaderOperations =
    ReaderOperationsAdapter(
        ReaderManagerFactory.readerManager(log, mode),
    )

interface ReaderOperations {
    val readerList: List<String>

    val readerWithCard: String?

    fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ): CardConnectionResult
}
