package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import kotlinx.io.bytestring.ByteString

/** Placeholder for REAL mode until a platform reader is injected. */
internal data object UnavailableReaderManager : ReaderManager {
    override fun getReaderList(): List<String> = emptyList()

    override fun getReaderWithCard(): String? = null

    override fun connect(reader: String): CardConnectionResult = CardConnectionResult.NotConnected

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ): CardConnectionResult = CardConnectionResult.NotConnected

    override fun sendCommand(apdu: APDU): SendCommandResult = SendCommandResult.NotConnected

    override fun sendRawCommand(command: ByteString): SendRawCommandResult = SendRawCommandResult.NotConnected

    override fun reset(): CardConnectionResult = CardConnectionResult.NotConnected
}
