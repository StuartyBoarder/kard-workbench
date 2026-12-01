package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import kotlinx.io.bytestring.ByteString
import java.time.LocalDate

internal const val TYP16_ENTRY_INDEX = 3

internal fun typ16IpeEntry() =
    ItsoDirectoryEntry.Ipe(
        oidExtensionFlag = false,
        oid = 0x123,
        type = 16,
        subType = 5,
        valueGroupPresent = false,
        iinInIpeDataset = false,
        expiryDate = ItsoDate.Valid(date = LocalDate.of(2002, 6, 24), rawBits = 0x07D0),
    )

internal fun typ16Ifr2AllOptional(): ByteString =
    buildTyp16Ipe(
        revision = 2,
        bitMap = 0x1F,
        idFlags = 0xCA,
        optional =
            OptionalElements(
                secondaryHolderId = 0x11223344L,
                forename = "Ada",
                surname = "Lovelace",
                halfDayOfWeek = 0x00FF,
                validAtOrFrom = "0102030405060708090A0B0C0D0E0F1011",
                validTo = "0708090A0B0C0D0E0F1011121314151617",
                iin = "633597",
            ),
    )

internal fun typ16Ifr2NoOptional(idFlags: Int = 0xCA): ByteString =
    buildTyp16Ipe(revision = 2, bitMap = 0, idFlags = idFlags)

internal fun typ16Ifr1IinAndNames(): ByteString =
    buildTyp16Ipe(
        revision = 1,
        bitMap = 0x07,
        idFlags = 0x30,
        optional =
            OptionalElements(
                secondaryHolderId = 0x11223344L,
                forename = "Bo",
                surname = "B",
                iin = "633597",
            ),
    )

internal fun typ16Ifr2InvalidDateOfBirth(): ByteString =
    buildTyp16Ipe(revision = 2, bitMap = 0, idFlags = 0xCA, dob = "19800017")

private data class OptionalElements(
    val secondaryHolderId: Long? = null,
    val forename: String? = null,
    val surname: String? = null,
    val halfDayOfWeek: Int? = null,
    val validAtOrFrom: String? = null,
    val validTo: String? = null,
    val iin: String? = null,
)

private fun buildTyp16Ipe(
    revision: Int,
    bitMap: Int,
    idFlags: Int,
    dob: String = "19800517",
    optional: OptionalElements = OptionalElements(),
): ByteString {
    val builder =
        typ16FieldBuilder {
            appendBits(value = 0, count = 6) // Placeholder
            appendBits(value = bitMap, count = 6)
            appendBits(value = revision, count = 4)

            appendByte(0xFF) // RemoveDate
            appendBytes(0x12, 0x34) // CPICC
            appendByte(idFlags) // IDFlags
            appendBits(1, 1) // RoundingFlagsEnable
            appendBits(0, 1) // RFU
            appendBits(15, 6) // PassbackTime
            appendHex(dob) // DateOfBirth
            appendByte(44) // Language
            appendBytes(0x01, 0x02, 0x03, 0x04) // HolderID
            appendBits(1, 1) // RoundingFlag
            appendBits(1, 1) // RoundingValueFlag

            if (revision == 1) {
                appendBits(2000, 14) // EntitlementExpiryDate
            } else {
                appendBits(1000, 14) // EntitlementStartDate
                appendBits(2000, 14) // EntitlementExpiryDate
                appendBits(0, 2) // RFU
            }

            depositFields()

            optional.secondaryHolderId?.let { appendWord(it) }
            optional.forename?.let { nameField(it) }
            optional.surname?.let { nameField(it) }
            optional.halfDayOfWeek?.let { appendBytes(it shr 8, it and 0xFF) }
            optional.validAtOrFrom?.let { appendHex(it) }
            optional.validTo?.let { appendHex(it) }

            val bodyBytes = (bitOffset + 7) / 8
            val unpaddedBytes = bodyBytes + if (optional.iin != null) 3 else 0
            val totalBytes = (unpaddedBytes + 3) / 4 * 4
            this.bitOffset = (totalBytes - 3) * 8

            optional.iin?.let { appendHex(it) }

            val ipeLength = totalBytes / 4
            writeBitsAt(targetBitOffset = 0, value = ipeLength, count = 6)
        }

    return ByteString(builder.bytes)
}

private fun typ16FieldBuilder(configure: Typ16FieldBuilder.() -> Unit): Typ16FieldBuilder =
    Typ16FieldBuilder(ByteArray(1024)).apply(configure)

private fun Typ16FieldBuilder.depositFields() {
    appendBits(1, 4) // DepositMethodOfPayment: cash
    appendBits(2050, 12) // DepositVATSalesTax: 20.50%
    appendBits(2, 4) // ShellDepositMethodOfPayment: cheque
    appendBits(0, 12) // ShellDepositVATSalesTax
    appendByte(0x50) // DepositCurrencyCode global x10, ShellDepositCode local x1
    appendBytes(0x04, 0xD2) // DepositAmount
    appendBytes(0x00, 0x63) // ShellDeposit
    appendByte(0x0F) // EntitlementCode
    appendByte(0x19) // ConcessionaryClass
}

private fun Typ16FieldBuilder.nameField(value: String) {
    appendByte(value.length)
    value.forEach { character -> appendByte(character.code) }
}

private class Typ16FieldBuilder(
    val bytes: ByteArray,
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
        require(value in 0 until (1 shl count))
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
