package io.github.stuartyboarder.kardworkbench.reader.api

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.util.toPaddedHex
import kotlinx.io.bytestring.ByteString

/** Platform reader SPI: desktop PC/SC and Android NFC provide implementations. */
interface ReaderManager {
    fun getReaderList(): ReaderListResult

    fun getReaderWithCard(): ReaderWithCardResult

    fun connect(reader: String): CardConnectionResult

    fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ): CardConnectionResult

    fun sendCommand(apdu: APDU): SendCommandResult

    fun sendRawCommand(command: ByteString): SendRawCommandResult

    fun reset(): CardConnectionResult
}

sealed interface SendCommandResult {
    data class Success(
        val hexSw: String,
        val status: StatusWord,
        val data: ByteString,
    ) : SendCommandResult

    data class Failure(
        val hexSw: String,
        val status: StatusWord,
        val data: ByteString,
    ) : SendCommandResult

    data object NotConnected : SendCommandResult

    companion object {
        fun from(response: ByteString): SendCommandResult {
            require(response.size >= 2) { "APDU response must contain SW1SW2" }
            val sw =
                ((response[response.size - 2].toInt() and 0xFF) shl 8) or
                    (response[response.size - 1].toInt() and 0xFF)
            val status = StatusWord.fromInt(sw)
            val data = response.substring(0, response.size - 2)
            return if (status.isSuccess) {
                Success(sw.toPaddedHex(4), status, data)
            } else {
                Failure(sw.toPaddedHex(4), status, data)
            }
        }
    }
}

sealed interface SendRawCommandResult {
    data class Success(
        val response: ByteString,
    ) : SendRawCommandResult

    data object NotConnected : SendRawCommandResult
}
