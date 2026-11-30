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
        valueGroupPresent = true,
        iinInIpeDataset = false,
        expiryDate = ItsoDate.Valid(date = LocalDate.of(2002, 6, 24), rawBits = 0x07D0),
    )

internal fun typ16Ifr2AllOptional(): ByteString =
    buildTyp16Ipe(
        revision = 2,
        bitMap = 0x1F,
        countWithoutPadding = 152,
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
    buildTyp16Ipe(revision = 2, bitMap = 0, countWithoutPadding = 29, idFlags = idFlags)

internal fun typ16Ifr1IinAndNames(): ByteString =
    buildTyp16Ipe(
        revision = 1,
        bitMap = 0x07,
        countWithoutPadding = 154,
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
    buildTyp16Ipe(revision = 2, bitMap = 0, countWithoutPadding = 29, idFlags = 0xCA, dob = "198A0517")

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
    countWithoutPadding: Int,
    idFlags: Int,
    dob: String = "19800517",
    optional: OptionalElements = OptionalElements(),
): ByteString {
    val totalLength = (countWithoutPadding + 3) / 4 * 4
    val builder =
        typ16FieldBuilder(totalLength) {
            bitsAt(bitOffset = 0, value = totalLength / 4, count = 6)
            bitsAt(bitOffset = 6, value = bitMap, count = 6)
            bitsAt(bitOffset = 12, value = revision, count = 4)

            byteAt(2, 0xFF) // RemoveDate
            bytesAt(3, 0x12, 0x34) // CPICC
            byteAt(5, idFlags) // IDFlags
            bitsAt(48, 1, 1) // RoundingFlagsEnable
            bitsAt(49, 0, 1) // RFU
            bitsAt(50, 15, 6) // PassbackTime
            hexAt(7, dob) // DateOfBirth
            byteAt(11, 44) // Language
            bytesAt(12, 0x01, 0x02, 0x03, 0x04) // HolderID
            bitsAt(128, 1, 1) // RoundingFlag
            bitsAt(129, 1, 1) // RoundingValueFlag

            if (revision == 1) {
                bitsAt(130, 1000, 14) // EntitlementStartDate
                bitsAt(144, 2000, 14) // EntitlementExpiryDate
                bitsAt(158, 0, 2) // RFU
            } else {
                bitsAt(130, 2000, 14) // EntitlementExpiryDate
            }

            val depositOffset = if (revision == 1) 20 else 18
            depositFields(depositOffset)

            val offsets =
                if (revision == 1) {
                    Typ16Offsets(
                        secondaryHolderId = 31,
                        forenameLength = 35,
                        forename = 36,
                        surnameLength = 75,
                        surname = 76,
                        halfDayOfWeek = 115,
                        validAtOrFrom = 117,
                        validTo = 134,
                        iin = 151,
                    )
                } else {
                    Typ16Offsets(
                        secondaryHolderId = 29,
                        forenameLength = 33,
                        forename = 34,
                        surnameLength = 73,
                        surname = 74,
                        halfDayOfWeek = 113,
                        validAtOrFrom = 115,
                        validTo = 132,
                        iin = 149,
                    )
                }

            optional.secondaryHolderId?.let { wordAt(offsets.secondaryHolderId, it) }
            optional.forename?.let { namedField(offsets.forenameLength, offsets.forename, it) }
            optional.surname?.let { namedField(offsets.surnameLength, offsets.surname, it) }
            optional.halfDayOfWeek?.let { bytesAt(offsets.halfDayOfWeek, it shr 8, it and 0xFF) }
            optional.validAtOrFrom?.let { hexAt(offsets.validAtOrFrom, it) }
            optional.validTo?.let { hexAt(offsets.validTo, it) }
            optional.iin?.let { hexAt(offsets.iin, it) }
        }

    return ByteString(*builder.bytes)
}

private fun typ16FieldBuilder(
    size: Int,
    configure: Typ16FieldBuilder.() -> Unit,
): Typ16FieldBuilder = Typ16FieldBuilder(ByteArray(size)).apply(configure)

private data class Typ16Offsets(
    val secondaryHolderId: Int,
    val forenameLength: Int,
    val forename: Int,
    val surnameLength: Int,
    val surname: Int,
    val halfDayOfWeek: Int,
    val validAtOrFrom: Int,
    val validTo: Int,
    val iin: Int,
)

private fun Typ16FieldBuilder.depositFields(offset: Int) {
    bitsAt(offset * 8, 1, 4) // DepositMethodOfPayment: cash
    bitsAt(offset * 8 + 4, 2050, 12) // DepositVATSalesTax: 20.50%
    bitsAt((offset + 2) * 8, 2, 4) // ShellDepositMethodOfPayment: cheque
    bitsAt((offset + 2) * 8 + 4, 0, 12) // ShellDepositVATSalesTax
    byteAt(offset + 4, 0x50) // DepositCurrencyCode global x10, ShellDepositCode local x1
    bytesAt(offset + 5, 0x04, 0xD2) // DepositAmount
    bytesAt(offset + 7, 0x00, 0x63) // ShellDeposit
    byteAt(offset + 9, 0x0F) // EntitlementCode
    byteAt(offset + 10, 0x19) // ConcessionaryClass
}

private fun Typ16FieldBuilder.namedField(
    lengthOffset: Int,
    valueOffset: Int,
    value: String,
) {
    require(value.length <= 39)
    byteAt(lengthOffset, value.length)
    value.forEachIndexed { index, character -> byteAt(valueOffset + index, character.code) }
}

private class Typ16FieldBuilder(
    val bytes: ByteArray,
) {
    fun byteAt(
        offset: Int,
        value: Int,
    ) {
        require(offset in bytes.indices)
        bytes[offset] = value.toByte()
    }

    fun bytesAt(
        offset: Int,
        vararg values: Int,
    ) = values.forEachIndexed { index, value -> byteAt(offset + index, value) }

    fun wordAt(
        offset: Int,
        value: Long,
    ) = bytesAt(offset, (value shr 24).toInt(), (value shr 16).toInt(), (value shr 8).toInt(), value.toInt())

    fun hexAt(
        offset: Int,
        value: String,
    ) = value.chunked(2).forEachIndexed { index, byte -> byteAt(offset + index, byte.toInt(16)) }

    fun bitsAt(
        bitOffset: Int,
        value: Int,
        count: Int,
    ) {
        require(value in 0 until (1 shl count))
        repeat(count) { index ->
            val bitIndex = bitOffset + index
            val mask = 1 shl (7 - bitIndex % 8)
            if ((value shr (count - 1 - index)) and 1 == 1) {
                bytes[bitIndex / 8] = (bytes[bitIndex / 8].toInt() or mask).toByte()
            } else {
                bytes[bitIndex / 8] = (bytes[bitIndex / 8].toInt() and mask.inv()).toByte()
            }
        }
    }
}
