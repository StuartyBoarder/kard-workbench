package io.github.stuartyboarder.kardworkbench.android.internal

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import kotlinx.io.bytestring.ByteString
import java.io.IOException

internal class NfcReaderManager(
    private val connectionProvider: () -> NfcConnection?,
) : ReaderManager {
    private var connection: NfcConnection? = null

    override fun getReaderList(): List<String> =
        (connection ?: connectionProvider())?.let { listOf(it.name) } ?: emptyList()

    override fun getReaderWithCard(): String? =
        connection?.takeIf { it.isConnected }?.name ?: connectionProvider()?.name

    override fun connect(reader: String): CardConnectionResult = connectToTag()

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ): CardConnectionResult =
        when (val result = connectToTag()) {
            is CardConnectionResult.Connected -> result
            else -> CardConnectionResult.NoCardPresent(reader)
        }

    override fun sendCommand(apdu: APDU): SendCommandResult =
        when (val result = sendRawCommand(apdu.bytes)) {
            is SendRawCommandResult.Success -> SendCommandResult.from(result.response)
            SendRawCommandResult.NotConnected -> SendCommandResult.NotConnected
        }

    override fun sendRawCommand(command: ByteString): SendRawCommandResult {
        val tag = connection?.takeIf { it.isConnected } ?: return SendRawCommandResult.NotConnected
        return try {
            SendRawCommandResult.Success(ByteString(tag.transceive(command.toByteArray())))
        } catch (e: IOException) {
            SendRawCommandResult.NotConnected
        }
    }

    override fun reset(): CardConnectionResult {
        connection?.close()
        connection = null
        return connectToTag()
    }

    private fun connectToTag(): CardConnectionResult {
        val tag = connection ?: connectionProvider() ?: return CardConnectionResult.NotConnected
        return try {
            tag.connect()
            connection = tag
            CardConnectionResult.Connected(tag.atrHex)
        } catch (e: IOException) {
            CardConnectionResult.NotConnected
        }
    }
}
