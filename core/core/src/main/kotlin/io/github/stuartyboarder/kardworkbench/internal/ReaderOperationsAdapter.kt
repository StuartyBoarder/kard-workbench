package io.github.stuartyboarder.kardworkbench.internal

import io.github.stuartyboarder.kardworkbench.api.ReaderOperations
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager

internal class ReaderOperationsAdapter(
    private val readerManager: ReaderManager,
) : ReaderOperations {
    override val readerList: ReaderListResult
        get() = readerManager.getReaderList()

    override val readerWithCard: ReaderWithCardResult
        get() = readerManager.getReaderWithCard()

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ) = readerManager.waitForCardInsert(reader, timeout)
}
