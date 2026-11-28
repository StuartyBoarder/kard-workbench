package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.util.toHex
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.append
import kotlinx.io.bytestring.buildByteString
import kotlinx.io.bytestring.hexToByteString
import kotlinx.io.bytestring.isNotEmpty

internal data class APDU(
    val cla: UByte,
    val ins: UByte,
    val p1: UByte,
    val p2: UByte,
    val data: ByteString? = null,
    val le: UByte? = null,
) {
    val bytes: ByteString
        get() =
            buildByteString {
                append(cla.toByte())
                append(ins.toByte())
                append(p1.toByte())
                append(p2.toByte())
                data?.takeIf { it.isNotEmpty() }?.let { payload ->
                    append(payload.size.toByte())
                    append(payload)
                }
                le?.let { append(it.toByte()) }
            }

    fun toHexString(separator: String = " "): String =
        buildList {
            add(cla.toHex())
            add(ins.toHex())
            add(p1.toHex())
            add(p2.toHex())
            data?.takeIf { it.isNotEmpty() }?.let {
                add(it.size.toByte().toHex())
                add(it.toHex())
            }
            le?.let { add(it.toHex()) }
        }.joinToString(separator)

    companion object {
        fun fromComponents(
            cla: Int,
            ins: Int,
            p1: Int,
            p2: Int,
            data: ByteString? = null,
            le: Int? = null,
        ): APDU =
            APDU(
                cla.requireByte("cla"),
                ins.requireByte("ins"),
                p1.requireByte("p1"),
                p2.requireByte("p2"),
                data,
                le?.requireByte("le"),
            )

        fun fromHex(
            cla: String,
            ins: String,
            p1: String,
            p2: String,
            data: String? = null,
            le: String? = null,
        ): APDU =
            fromComponents(
                cla = cla.toInt(16),
                ins = ins.toInt(16),
                p1 = p1.toInt(16),
                p2 = p2.toInt(16),
                data = data?.toDataBytes(),
                le = le?.trim()?.takeIf { it.isNotEmpty() }?.toInt(16),
            )

        fun buildSelectCommand(fid: String): APDU = fromComponents(0x00, 0xA4, 0x00, 0x00, fid.hexToByteString(), 0x00)

        fun buildReadBinaryCommand(
            offset: Int,
            length: Int,
        ): APDU =
            fromComponents(
                cla = 0x00,
                ins = 0xB0,
                p1 = offset ushr 8,
                p2 = offset and 0xFF,
                le = length,
            )

        fun buildReadRecordCommand(
            record: Int,
            sfi: Int,
        ): APDU =
            fromComponents(
                cla = 0x00,
                ins = 0xB2,
                p1 = record and 0xFF,
                p2 = ((sfi shl 3) or 4) and 0xFF,
                le = 0x00,
            )

        private fun Int.requireByte(field: String): UByte {
            require(this in 0..0xFF) { "$field must be in 0..255 but was $this" }
            return toUByte()
        }

        private fun String.toDataBytes(): ByteString? =
            filterNot { it.isWhitespace() }
                .takeIf { it.isNotEmpty() }
                ?.hexToByteString()
    }
}
