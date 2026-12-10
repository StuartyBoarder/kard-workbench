package io.github.stuartyboarder.kardworkbench.itso.internal

import kotlinx.io.bytestring.ByteString

internal const val TYP14_ENTRY_INDEX = 4

// TYP 14 values shared by the parser and processor tests.
internal const val TYP14_REMOVE_DATE = 0xFF
internal const val TYP14_CPICC = 0x1234
internal const val TYP14_ID_FLAGS = 0x53
internal const val TYP14_PASSBACK_TIME = 15
internal const val TYP14_HOLDER_ID = 0x01020304L
internal const val TYP14_ENTITLEMENT_START_DATE = 1000
internal const val TYP14_ENTITLEMENT_EXPIRY_DATE = 2000
internal const val TYP14_DEPOSIT_CURRENCY = 0x05
internal const val TYP14_DEPOSIT_METHOD_OF_PAYMENT = 0x01
internal const val TYP14_DEPOSIT_VAT = 2050
internal const val TYP14_DEPOSIT_AMOUNT = 1234
internal const val TYP14_ENTITLEMENT_CODE = 15
internal const val TYP14_CONCESSIONARY_CLASS = 25

internal fun typ14IpeEntry() = ipeDirEntry(typ = 14)

internal fun typ14Ifr2AllOptional(): ByteString =
    buildTyp14Ipe(
        revision = 2,
        optional =
            Typ14OptionalElements(
                secondaryHolderId = 0x11223344L,
                halfDayOfWeek = 0x00FF,
                validAtOrFrom = "CB0430303030",
                validTo = "CB0431313131",
                iin = "633597",
            ),
    )

internal fun typ14Ifr2NoOptional(): ByteString = buildTyp14Ipe(revision = 2)

internal fun typ14Ifr2IinOnly(): ByteString =
    buildTyp14Ipe(
        revision = 2,
        optional = Typ14OptionalElements(iin = "633597"),
    )

internal fun typ14Ifr2SecondaryHolderAndValidTo(): ByteString =
    buildTyp14Ipe(
        revision = 2,
        optional =
            Typ14OptionalElements(
                secondaryHolderId = 0x11223344L,
                validTo = "CB0431313131",
            ),
    )

internal fun typ14Ifr1AllOptional(): ByteString =
    buildTyp14Ipe(
        revision = 1,
        optional =
            Typ14OptionalElements(
                secondaryHolderId = 0x11223344L,
                halfDayOfWeek = 0x00FF,
                validAtOrFrom = "CB0430303030",
                validTo = "CB0431313131",
                iin = "633597",
            ),
    )

internal fun typ14Ifr1NoOptional(): ByteString = buildTyp14Ipe(revision = 1)

internal fun typ14WithRevision(revision: Int): ByteString = buildTyp14Ipe(revision = 2, formatRevision = revision)

internal fun typ14WithBitMap(bitMap: Int): ByteString = buildTyp14Ipe(revision = 2, bitMap = bitMap)

internal fun typ14WithIpeLength(ipeLength: Int): ByteString = buildTyp14Ipe(revision = 2, ipeLength = ipeLength)

internal fun typ14WithRoundingFlags(
    roundingFlagsEnable: Boolean,
    roundingFlag: Boolean,
    roundingValueFlag: Boolean,
): ByteString =
    buildTyp14Ipe(
        revision = 2,
        roundingFlagsEnable = roundingFlagsEnable,
        roundingFlag = roundingFlag,
        roundingValueFlag = roundingValueFlag,
    )

private data class Typ14OptionalElements(
    val secondaryHolderId: Long? = null,
    val halfDayOfWeek: Int? = null,
    val validAtOrFrom: String? = null,
    val validTo: String? = null,
    val iin: String? = null,
)

// ITSO TS 1000-5:2025-03, Tables 20, 20a, 21 and 21a: build one TYP 14 IPE data group as handed
// to the parser. IFR 2 adds EntitlementStartDate and six RFU bits before the deposit.
private fun buildTyp14Ipe(
    revision: Int,
    formatRevision: Int = revision,
    bitMap: Int? = null,
    ipeLength: Int? = null,
    roundingFlagsEnable: Boolean = true,
    roundingFlag: Boolean = true,
    roundingValueFlag: Boolean = true,
    optional: Typ14OptionalElements = Typ14OptionalElements(),
): ByteString {
    require((optional.halfDayOfWeek == null) == (optional.validAtOrFrom == null)) {
        "halfDayOfWeek and validAtOrFrom must be present or absent together"
    }

    var computedBitMap = 0
    if (optional.iin != null) computedBitMap = computedBitMap or 0x01
    if (optional.secondaryHolderId != null) computedBitMap = computedBitMap or 0x02
    if (optional.halfDayOfWeek != null) computedBitMap = computedBitMap or 0x04
    if (optional.validTo != null) computedBitMap = computedBitMap or 0x08

    val builder =
        IpeBuilder().apply {
            appendBits(value = 0, count = 6) // IPELength placeholder
            appendBits(value = bitMap ?: computedBitMap, count = 6)
            appendBits(value = formatRevision, count = 4)

            appendByte(TYP14_REMOVE_DATE)
            appendBytes((TYP14_CPICC shr 8) and 0xFF, TYP14_CPICC and 0xFF)
            appendByte(TYP14_ID_FLAGS)
            appendBits(if (roundingFlagsEnable) 1 else 0, 1)
            appendBits(0, 1) // RFU
            appendBits(TYP14_PASSBACK_TIME, 6)
            appendWord(TYP14_HOLDER_ID)
            appendBits(if (roundingFlag) 1 else 0, 1)
            appendBits(if (roundingValueFlag) 1 else 0, 1)

            if (revision == 1) {
                appendBits(TYP14_ENTITLEMENT_EXPIRY_DATE, 14)
                appendBits(0, 4) // RFU
            } else {
                appendBits(TYP14_ENTITLEMENT_START_DATE, 14)
                appendBits(TYP14_ENTITLEMENT_EXPIRY_DATE, 14)
                appendBits(0, 6) // RFU
            }

            appendBits(TYP14_DEPOSIT_CURRENCY, 4)
            appendBits(TYP14_DEPOSIT_METHOD_OF_PAYMENT, 4)
            appendBits(TYP14_DEPOSIT_VAT, 12)
            appendBits(TYP14_DEPOSIT_AMOUNT, 16)
            appendByte(TYP14_ENTITLEMENT_CODE)
            appendByte(TYP14_CONCESSIONARY_CLASS)

            optional.secondaryHolderId?.let { appendWord(it) }
            optional.halfDayOfWeek?.let { appendBytes(it shr 8, it and 0xFF) }
            optional.validAtOrFrom?.let { appendHex(it) }
            optional.validTo?.let { appendHex(it) }

            val bodyBytes = (bitOffset + 7) / 8
            val unpaddedBytes = bodyBytes + if (optional.iin != null) 3 else 0
            val totalBytes = (unpaddedBytes + 3) / 4 * 4
            bitOffset = (totalBytes - 3) * 8

            optional.iin?.let { appendHex(it) }

            writeBitsAt(targetBitOffset = 0, value = ipeLength ?: (totalBytes / 4), count = 6)
        }

    return ByteString(builder.bytes)
}
