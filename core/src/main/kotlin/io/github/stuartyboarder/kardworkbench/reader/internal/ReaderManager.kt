package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import kotlinx.io.bytestring.ByteString

internal interface ReaderManager {
    fun getReaderList(): List<String>

    fun getReaderWithCard(): String?

    fun connect(reader: String): CardConnectionResult

    fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ): CardConnectionResult

    fun sendCommand(apdu: APDU): SendCommandResult

    fun sendRawCommand(command: ByteString): SendRawCommandResult

    fun reset(): CardConnectionResult
}

internal sealed interface SendCommandResult {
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
}

internal sealed interface SendRawCommandResult {
    data class Success(
        val response: ByteString,
    ) : SendRawCommandResult

    data object NotConnected : SendRawCommandResult
}
