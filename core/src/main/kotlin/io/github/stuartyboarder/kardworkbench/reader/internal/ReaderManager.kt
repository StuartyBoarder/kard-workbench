package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import kotlinx.io.bytestring.ByteString

internal interface ReaderManager {
    fun getReaderList(): List<String>

    fun getReaderWithCard(): String?

    fun connect(reader: String): CardConnectionResult

    fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ): CardConnectionResult

    fun sendCommand(apdu: APDU): APDUResponse

    fun sendRawCommand(command: ByteString): ByteString

    fun reset(): CardConnectionResult
}
