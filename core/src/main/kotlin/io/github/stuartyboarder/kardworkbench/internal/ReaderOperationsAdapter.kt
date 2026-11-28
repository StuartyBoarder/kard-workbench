package io.github.stuartyboarder.kardworkbench.internal

import io.github.stuartyboarder.kardworkbench.api.ReaderOperations
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManager

internal class ReaderOperationsAdapter(
    private val readerManager: ReaderManager,
) : ReaderOperations {
    override val readerList: List<String>
        get() = readerManager.getReaderList()

    override val readerWithCard: String?
        get() = readerManager.getReaderWithCard()

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ) = readerManager.waitForCardInsert(reader, timeout)
}
