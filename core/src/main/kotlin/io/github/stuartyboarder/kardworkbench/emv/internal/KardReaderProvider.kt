package io.github.stuartyboarder.kardworkbench.emv.internal

import com.github.devnied.emvnfccard.parser.IProvider
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.SendRawCommandResult
import kotlinx.io.bytestring.ByteString

internal class KardReaderProvider(
    private val readerManager: ReaderManager,
) : IProvider {
    override fun transceive(pCommand: ByteArray): ByteArray =
        when (val response = readerManager.sendRawCommand(ByteString(pCommand))) {
            SendRawCommandResult.NotConnected -> throw NotConnectedException()
            is SendRawCommandResult.Success -> response.response.toByteArray()
        }

    override fun getAt(): ByteArray =
        when (val result = readerManager.reset()) {
            is CardConnectionResult.Connected -> result.atr.hexToByteArray()
            is CardConnectionResult.NoCardPresent -> throw IllegalStateException(
                "No card present in reader ${result.reader}",
            )
            CardConnectionResult.NotConnected -> throw NotConnectedException()
        }
}

internal class NotConnectedException : Exception()
