package io.github.stuartyboarder.kardworkbench.emv.internal

import com.github.devnied.emvnfccard.parser.IProvider
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManager
import kotlinx.io.bytestring.ByteString

internal class KardReaderProvider(
    private val readerManager: ReaderManager,
) : IProvider {
    override fun transceive(pCommand: ByteArray): ByteArray =
        readerManager.sendRawCommand(ByteString(pCommand)).toByteArray()

    override fun getAt(): ByteArray =
        when (val result = readerManager.reset()) {
            is CardConnectionResult.Connected -> result.atr.hexToByteArray()
            is CardConnectionResult.NoCardPresent -> throw IllegalStateException(
                "No card present in reader ${result.reader}",
            )
            CardConnectionResult.NotConnected -> throw IllegalStateException(
                "Not connected to any reader",
            )
        }
}
