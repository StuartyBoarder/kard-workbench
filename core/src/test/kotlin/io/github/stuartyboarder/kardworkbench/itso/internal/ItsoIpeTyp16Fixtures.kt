package io.github.stuartyboarder.kardworkbench.itso.internal

import kotlinx.io.bytestring.ByteString

internal const val TYP16_ENTRY_INDEX = 3

internal fun typ16IpeEntry() = ipeDirEntry(typ = 16)

internal fun typ16Ifr2AllOptional(): ByteString =
    buildTyp16Ipe(
        revision = 2,
        idFlags = 0xCA,
        optional =
            OptionalElements(
                secondaryHolderId = 0x11223344L,
                forename = "Ada",
                surname = "Lovelace",
                halfDayOfWeek = 0x00FF,
                validAtOrFrom = "CB0430303030",
                validTo = "CB0431313131",
                iin = "633597",
            ),
    )

internal fun typ16Ifr2NoOptional(idFlags: Int = 0xCA): ByteString = buildTyp16Ipe(revision = 2, idFlags = idFlags)

internal fun typ16Ifr1IinAndNames(): ByteString =
    buildTyp16Ipe(
        revision = 1,
        idFlags = 0x30,
        optional =
            OptionalElements(
                secondaryHolderId = 0x11223344L,
                forename = "Bo",
                surname = "B",
                iin = "633597",
            ),
    )

internal fun typ16Ifr2InvalidDateOfBirth(): ByteString = buildTyp16Ipe(revision = 2, idFlags = 0xCA, dob = "19800017")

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
    idFlags: Int,
    dob: String = "19800517",
    optional: OptionalElements = OptionalElements(),
): ByteString {
    require((optional.forename == null) == (optional.surname == null)) {
        "forename and surname must be present or absent together"
    }
    require((optional.halfDayOfWeek == null) == (optional.validAtOrFrom == null)) {
        "halfDayOfWeek and validAtOrFrom must be present or absent together"
    }

    var bitMap = 0
    if (optional.secondaryHolderId != null) bitMap = bitMap or 0x02
    if (optional.forename != null) bitMap = bitMap or 0x04
    if (optional.halfDayOfWeek != null) bitMap = bitMap or 0x08
    if (optional.validTo != null) bitMap = bitMap or 0x10
    if (optional.iin != null) bitMap = bitMap or 0x01

    val builder =
        IpeBuilder().apply {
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

private fun IpeBuilder.depositFields() {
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

private fun IpeBuilder.nameField(value: String) {
    appendByte(value.length)
    value.forEach { character -> appendByte(character.code) }
}
