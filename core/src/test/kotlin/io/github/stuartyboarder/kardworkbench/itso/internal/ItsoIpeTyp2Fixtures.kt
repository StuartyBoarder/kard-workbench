package io.github.stuartyboarder.kardworkbench.itso.internal

import kotlinx.io.bytestring.ByteString

internal fun typ2IpeEntry(valueGroupPresent: Boolean = false) =
    ipeDirEntry(typ = 2, valueGroupPresent = valueGroupPresent)

// TYP 2 IFR 1 values shared by the parser and processor tests.
internal const val TYP2_REMOVE_DATE = 0xFF
internal const val TYP2_PRODUCT_RETAILER = 0x1234
internal const val TYP2_THRESHOLD = 500
internal const val TYP2_TOP_UP_AMOUNT = 1000
internal const val TYP2_MAX_VALUE2 = 5000
internal const val TYP2_MAXIMUM_NEGATIVE_AMOUNT = 250
internal const val TYP2_DEPOSIT_AMOUNT = 300
internal const val TYP2_START_DATE_AUTO_TOP_UP = 0x03E8
internal const val TYP2_DEPOSIT_METHOD_OF_PAYMENT = 0x01
internal const val TYP2_DEPOSIT_CURRENCY = 0x05
internal const val TYP2_DEPOSIT_VAT = 0x123

// A TYP 2 IFR 1 IPE data group (ITSO TS 1000-5:2025-03, Table 2): 22 bytes of mandatory data,
// zero padding to the 4-byte block size, an optional IIN in the last 3 bytes, then the 16-byte
// IPE trailer that sits outside the IPE data group.
internal fun typ2Payload(
    flags: Int = 0,
    iin: String? = null,
    bitMap: Int = if (iin != null) 0x01 else 0x00,
    formatRevision: Int = 1,
    ipeLength: Int? = null,
    paddingByte: Int = 0,
): ByteString {
    val unpaddedBytes = 22 + if (iin != null) 3 else 0
    val totalBytes = (unpaddedBytes + 3) / 4 * 4
    return ByteString(
        IpeBuilder(totalBytes + IPE_TRAILER_BYTES)
            .apply {
                appendBits(ipeLength ?: (totalBytes / 4), 6) // IPELength in 4-byte blocks
                appendBits(bitMap, 6) // IPEBitMap
                appendBits(formatRevision, 4) // IPEFormatRevision
                appendBits(TYP2_REMOVE_DATE, 8) // RemoveDate
                appendBits(TYP2_PRODUCT_RETAILER, 16) // ProductRetailer
                appendBits(flags, 8) // TYP2Flags
                appendBits(TYP2_THRESHOLD, 16) // Threshold
                appendBits(TYP2_TOP_UP_AMOUNT, 16) // TopUpAmount
                appendBits(TYP2_MAX_VALUE2, 16) // MaxValue2
                appendBits(TYP2_MAXIMUM_NEGATIVE_AMOUNT, 16) // MaximumNegativeAmount
                appendBits(TYP2_DEPOSIT_AMOUNT, 16) // DepositAmount
                appendBits(TYP2_START_DATE_AUTO_TOP_UP, 14) // StartDateAutoTopUp
                appendBits(0, 14) // RFU
                appendBits(TYP2_DEPOSIT_METHOD_OF_PAYMENT, 4) // DepositMethodOfPayment
                appendBits(TYP2_DEPOSIT_CURRENCY, 4) // DepositCurrencyCode
                appendBits(TYP2_DEPOSIT_VAT, 12) // DepositVATSalesTax

                if (totalBytes > unpaddedBytes) {
                    appendByte(paddingByte) // first padding byte
                }
                bitOffset = (totalBytes - 3) * 8
                iin?.let { appendHex(it) }
            }.bytes,
    )
}

// One 15-byte TYP 2 value record (ITSO TS 1000-5:2025-03, Table 4).
internal fun typ2ValueRecord(
    transactionType: Int = 0x1,
    transactionSequenceNumber: Int = 0x222,
    dateTimeStamp: Int = 0x333333,
    isamIdModifier: Long = 0x44444444,
    actionSequenceNumber: Int = 0x55,
    value: Int = 0x04D2,
    valueCurrency: Int = 0x05,
    countJourneyLegs: Int = 0x3,
    cumulativeFare: Int = 0x1ABC,
    typ2ValueFlags: Int = 0x05,
) = ByteString(
    IpeBuilder(15)
        .apply {
            appendBits(transactionType, 4)
            appendBits(transactionSequenceNumber, 12)
            appendBits(dateTimeStamp, 24)
            appendWord(isamIdModifier)
            appendByte(actionSequenceNumber)
            appendBits(value, 16)
            appendBits(valueCurrency, 4)
            appendBits(countJourneyLegs, 4)
            appendBits(cumulativeFare, 13)
            appendBits(typ2ValueFlags, 3)
        }.bytes,
)

// A value record data group with up to five records. VGBitMap marks the records present from
// its most significant presence bit down, matching the shared value group parser.
internal fun typ2ValueRecordDataGroup(
    records: List<ByteString>,
    vgFormatRevision: Int = 9,
): ByteString {
    require(records.size in 0..5) { "VGBitMap supports 0 to 5 value records" }
    val datasetBytes = 2 + records.size * 15
    val paddedBytes = (datasetBytes + 3) / 4 * 4
    val presence = ((1 shl records.size) - 1) shl (6 - records.size)
    return ByteString(
        IpeBuilder(paddedBytes)
            .apply {
                appendBits(paddedBytes / 4, 6) // VGLength
                appendBits(presence, 6) // VGBitMap
                appendBits(vgFormatRevision, 4) // VGFormatRevision
                records.forEach { record ->
                    record.toByteArray().forEach { appendByte(it.toInt() and 0xFF) }
                }
            }.bytes,
    )
}
