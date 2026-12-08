package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import kotlinx.datetime.LocalDate
import kotlinx.io.bytestring.ByteString

internal fun ipeDirEntry(
    oid: Int = 123,
    typ: Int = 1,
    valueGroupPresent: Boolean = false,
) = ItsoDirectoryEntry.Ipe(
    oidExtensionFlag = false,
    oid = oid,
    typ = typ,
    ptyp = 5,
    valueGroupPresent = valueGroupPresent,
    iinInIpeDataset = false,
    expiryDate = ItsoDate.Valid(date = LocalDate(2002, 6, 24), rawBits = 0x07D0),
)

internal class IpeBuilder(
    byteLength: Int = 256,
    val bytes: ByteArray = ByteArray(byteLength),
) {
    var bitOffset = 0

    fun appendByte(value: Int) {
        bytes[bitOffset / 8] = value.toByte()
        bitOffset += 8
    }

    fun appendBytes(vararg values: Int) = values.forEach { value -> appendByte(value) }

    fun appendWord(value: Long) =
        appendBytes((value shr 24).toInt(), (value shr 16).toInt(), (value shr 8).toInt(), value.toInt())

    fun appendHex(value: String) = value.chunked(2).forEach { byte -> appendByte(byte.toInt(16)) }

    fun appendBits(
        value: Int,
        count: Int,
    ) {
        writeBitsAt(bitOffset, value, count)
        bitOffset += count
    }

    fun writeBitsAt(
        targetBitOffset: Int,
        value: Int,
        count: Int,
    ) {
        require(value in 0 until (1 shl count)) { "value $value is too large to encode in $count bits" }
        repeat(count) { index ->
            val bitIndex = targetBitOffset + index
            val byteIndex = bitIndex / 8
            val mask = 1 shl (7 - bitIndex % 8)
            if ((value shr (count - 1 - index)) and 1 == 1) {
                bytes[byteIndex] = (bytes[byteIndex].toInt() or mask).toByte()
            } else {
                bytes[byteIndex] = (bytes[byteIndex].toInt() and mask.inv()).toByte()
            }
        }
    }
}

internal fun ipeBytes(
    length: Int,
    endSentinel: Int = 0xAA,
    padding: Int = 0,
): ByteString =
    ByteString(
        IpeBuilder(length + padding)
            .apply {
                writeBitsAt(targetBitOffset = 0, value = (length - IPE_TRAILER_BYTES) / 4, count = 6)
                bytes[length - 1] = endSentinel.toByte() // easy to spot where the data ends
            }.bytes,
    )
