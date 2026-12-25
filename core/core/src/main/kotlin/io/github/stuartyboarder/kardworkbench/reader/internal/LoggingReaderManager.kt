package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import io.github.stuartyboarder.kardworkbench.util.toHex
import kotlinx.io.bytestring.ByteString

internal class LoggingReaderManager(
    private val delegate: ReaderManager,
    private val log: CardLog,
) : ReaderManager by delegate {
    override fun connect(reader: String) =
        delegate.connect(reader).also {
            log.logIf(LogItem.ATR) {
                if (it is CardConnectionResult.Connected) {
                    line("ATR: ${it.atr}")
                }
            }
        }

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ) = delegate.waitForCardInsert(reader, timeout).also {
        log.logIf(LogItem.ATR) {
            if (it is CardConnectionResult.Connected) {
                line("ATR: ${it.atr}")
            }
        }
    }

    override fun sendCommand(apdu: APDU): SendCommandResult {
        logger.debug { "APDU:   ${apdu.toHexString()}" }
        log.logIfNoBlank(LogItem.APDU) { line("APDU:   ${apdu.toHexString()}") }
        return delegate.sendCommand(apdu).also { response ->
            if (response is SendCommandResult.Success) {
                logger.debug { "SW1SW2: ${response.hexSw}" }
                logger.debug { "Data:   ${response.data.toHex()}" }
            } else if (response is SendCommandResult.Failure) {
                logger.debug { "SW1SW2: ${response.hexSw}" }
            }
            log.logIf(LogItem.APDU) {
                if (response is SendCommandResult.Success) {
                    line("SW1SW2: ${response.hexSw}")
                    line("Data:   ${response.data.toHex()}")
                } else if (response is SendCommandResult.Failure) {
                    line("SW1SW2: ${response.hexSw}")
                }
            }
        }
    }

    override fun sendRawCommand(command: ByteString): SendRawCommandResult {
        log.logIfNoBlank(LogItem.APDU) { line("APDU:   ${command.toHex(" ")}") }
        return delegate.sendRawCommand(command).also { response ->
            log.logIf(LogItem.APDU) {
                if (response is SendRawCommandResult.Success) {
                    line("Data:   ${response.response.toHex(" ")}")
                }
            }
        }
    }

    companion object {
        val logger = KotlinLogging.logger { }
    }
}
