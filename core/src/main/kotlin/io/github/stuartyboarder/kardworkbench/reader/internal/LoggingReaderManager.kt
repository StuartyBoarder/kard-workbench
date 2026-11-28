package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.util.toHex
import kotlinx.io.bytestring.ByteString

internal class LoggingReaderManager(
    private val delegate: ReaderManager,
    private val log: CardLog,
) : ReaderManager by delegate {
    override fun connect(reader: String) =
        delegate.connect(reader).also {
            log.logIf(LogItem.ATR) { line("ATR: $it") }
        }

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ) = delegate.waitForCardInsert(reader, timeout).also {
        log.logIf(LogItem.ATR) { line("ATR: $it") }
    }

    override fun sendCommand(apdu: APDU): APDUResponse {
        log.logIfNoBlank(LogItem.APDU) { line("APDU:   ${apdu.toHexString()}") }
        return delegate.sendCommand(apdu).also { response ->
            log.logIf(LogItem.APDU) {
                line("SW1SW2: ${response.hexSw}")
                line("Data:   ${response.data.toHex()}")
            }
        }
    }

    override fun sendRawCommand(command: ByteString): ByteString {
        log.logIfNoBlank(LogItem.APDU) { line("APDU:   ${command.toHex(" ")}") }
        return delegate.sendRawCommand(command).also { response ->
            log.logIf(LogItem.APDU) {
                line("Data:   ${response.toHex(" ")}")
            }
        }
    }
}
