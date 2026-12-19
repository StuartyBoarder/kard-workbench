package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import kotlinx.io.bytestring.ByteString

internal class ModeSelectingReaderManager(
    private val mode: () -> ReaderMode,
    private val simulated: ReaderManager,
    private val real: ReaderManager,
) : ReaderManager {
    private val current: ReaderManager
        get() =
            when (mode()) {
                ReaderMode.SIMULATED -> simulated
                ReaderMode.REAL -> real
            }

    override fun getReaderList() = current.getReaderList()

    override fun getReaderWithCard() = current.getReaderWithCard()

    override fun connect(reader: String): CardConnectionResult = current.connect(reader)

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ): CardConnectionResult = current.waitForCardInsert(reader, timeout)

    override fun sendCommand(apdu: APDU) = current.sendCommand(apdu)

    override fun sendRawCommand(command: ByteString) = current.sendRawCommand(command)

    override fun reset(): CardConnectionResult = current.reset()
}
