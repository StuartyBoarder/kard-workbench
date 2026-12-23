package io.github.stuartyboarder.kardworkbench.app.common

import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import kotlinx.io.bytestring.ByteString

/** Sends each call to the simulator while it is switched on, and to the platform reader otherwise. */
internal class SwitchableReaderManager(
    private val platform: ReaderManager,
    private val simulator: ReaderManager,
    private val isSimulator: () -> Boolean,
) : ReaderManager {
    private val current: ReaderManager
        get() = if (isSimulator()) simulator else platform

    override fun getReaderList() = current.getReaderList()

    override fun getReaderWithCard() = current.getReaderWithCard()

    override fun connect(reader: String) = current.connect(reader)

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ) = current.waitForCardInsert(reader, timeout)

    override fun sendCommand(apdu: APDU) = current.sendCommand(apdu)

    override fun sendRawCommand(command: ByteString) = current.sendRawCommand(command)

    override fun reset() = current.reset()
}
