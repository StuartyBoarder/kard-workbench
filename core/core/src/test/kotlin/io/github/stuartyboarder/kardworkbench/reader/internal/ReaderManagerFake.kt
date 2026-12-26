package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import io.github.stuartyboarder.kardworkbench.util.toHex
import io.github.stuartyboarder.kardworkbench.util.toPaddedHex
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString

/**
 * A programmable [ReaderManager] for tests. It records interactions and returns
 * scripted responses, with sensible defaults so simple tests need no setup.
 * READ RECORD and READ BINARY report end-of-file by default, so bulk reads terminate.
 */
internal class ReaderManagerFake(
    val readers: List<String> = listOf(DEFAULT_READER),
    val atr: String = fakeAtr(),
    val commands: Map<String, SendCommandResult> = emptyMap(),
    val rawCommands: Map<String, String> = emptyMap(),
    val resetResult: CardConnectionResult = CardConnectionResult.Connected(atr),
) : ReaderManager {
    val sentCommands = mutableListOf<String>()

    override fun getReaderList(): ReaderListResult = ReaderListResult.Success(readers)

    override fun getReaderWithCard(): ReaderWithCardResult =
        readers.firstOrNull()?.let(ReaderWithCardResult::Found) ?: ReaderWithCardResult.NotFound

    override fun connect(reader: String) = CardConnectionResult.Connected(atr)

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ) = CardConnectionResult.Connected(atr)

    override fun sendCommand(apdu: APDU) =
        apdu
            .toHexString("")
            .also(sentCommands::add)
            .let { commands[it] ?: error() }

    override fun sendRawCommand(command: ByteString) =
        SendRawCommandResult.Success(
            command
                .toHex()
                .also(sentCommands::add)
                .let { rawCommands[it] ?: "6A82" }
                .hexToByteString(),
        )

    override fun reset() = resetResult

    companion object {
        const val DEFAULT_READER = "Virtual Reader"

        fun fakeAtr() = "3B00"

        fun select(fid: String) = "00A4000002${fid}00"

        fun success(dataHex: String = "") =
            SendCommandResult.Success(
                "9000",
                StatusWord.Success,
                dataHex.hexToByteString(),
            )

        fun error(
            status: StatusWord = StatusWord.FileNotFound,
            dataHex: String = "",
        ) = SendCommandResult.Failure(
            status.sw.toPaddedHex(4),
            status,
            dataHex.hexToByteString(),
        )
    }
}
