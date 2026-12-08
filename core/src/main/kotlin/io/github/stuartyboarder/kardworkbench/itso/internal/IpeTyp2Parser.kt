package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2Flags
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2ValueFlags
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentAmount
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecord
import io.github.stuartyboarder.kardworkbench.util.BitReader
import kotlinx.io.bytestring.ByteString

// ITSO TS 1000-5:2025-03, clause 2.2: Format Revision 1 uses VGFormatRevision 9.
private const val TYP2_VG_FORMAT_REVISION = 9

internal fun List<ByteString>.parseIpeTyp2(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
): IpeTyp2 {
    val reader = BitReader(first())

    val header = reader.readIpeHeader()
    require(header.formatRevision == 1) { "unsupported IPEFormatRevision ${header.formatRevision}" }
    val bitMap = header.bitMap.decodeBitMap()

    val removeDate = reader.readBits(8)
    val productRetailer = reader.readBits(16)
    val typ2Flags = reader.readBits(8).decodeIpeTyp2Flags()
    val threshold = reader.readBits(16)
    val topUpAmount = reader.readBits(16)
    val maxValue2 = reader.readBits(16)
    val maximumNegativeAmount = reader.readBits(16)
    val depositAmount = reader.readBits(16).toLong()
    val startDateAutoTopUp = reader.readItsoDate()
    reader.readBits(14) // RFU
    val depositMethodOfPayment = reader.readPaymentMethod()
    val depositCurrency = Currency.fromNibble(reader.readBits(4))
    val depositVatSalesTax = reader.readPercentage()

    val iin = reader.readPaddingAndIin(header.byteLength, bitMap.iinPresent)

    val valueRecordDataGroups =
        if (entry.valueGroupPresent) {
            drop(1).map {
                it.parseValueRecordDataGroup(entry, TYP2_VG_FORMAT_REVISION)
            }
        } else {
            null
        }

    return IpeTyp2(
        entryIndex = entryIndex,
        entry = entry,
        ipeHeader = header,
        removeDate = removeDate,
        productRetailer = productRetailer,
        typ2Flags = typ2Flags,
        threshold = threshold,
        topUpAmount = topUpAmount,
        maxValue2 = maxValue2,
        maximumNegativeAmount = maximumNegativeAmount,
        deposit =
            PaymentAmount(
                amount = depositAmount,
                currency = depositCurrency,
                methodOfPayment = depositMethodOfPayment,
                vatSalesTax = depositVatSalesTax,
            ),
        startDateAutoTopUp = startDateAutoTopUp,
        iin = iin,
        valueRecordDataGroups = valueRecordDataGroups,
    )
}

// ITSO TS 1000-5:2025-03, Table 4: Value is VALS (16-bit two's complement); CumulativeFare is a
// 13-bit VALI and TYP2ValueFlags fills the remaining 3 bits.
internal fun ByteString.parseIpeTyp2ValueRecord(): ValueRecord {
    val reader = BitReader(this)
    val common = reader.readValueRecordCommon()
    val value = reader.readBits(16).toShort().toInt()
    val valueCurrency = Currency.fromNibble(reader.readBits(4))
    val countJourneyLegs = reader.readBits(4)
    val cumulativeFare = reader.readBits(13)
    val typ2ValueFlags = reader.readBits(3).decodeIpeTyp2ValueFlags()

    return IpeTyp2ValueRecord(
        transactionType = common.transactionType,
        transactionSequenceNumber = common.transactionSequenceNumber,
        dateTimeStamp = common.dateTimeStamp,
        isamIdModifier = common.isamIdModifier,
        actionSequenceNumber = common.actionSequenceNumber,
        value = value,
        valueCurrency = valueCurrency,
        countJourneyLegs = countJourneyLegs,
        cumulativeFare = cumulativeFare,
        typ2ValueFlags = typ2ValueFlags,
    )
}

private data class IpeTyp2BitMap(
    val iinPresent: Boolean,
)

private fun Int.decodeBitMap() =
    IpeTyp2BitMap(
        iinPresent = this and 0x01 != 0,
    )

private fun Int.decodeIpeTyp2Flags() =
    IpeTyp2Flags(
        raw = this,
        printTicket = this and 0x20 != 0,
        printReceipt = this and 0x40 != 0,
    )

private fun Int.decodeIpeTyp2ValueFlags() =
    IpeTyp2ValueFlags(
        raw = this,
        autoTopUp = this and 0x01 != 0,
        ipePriorityOverride = this and 0x02 != 0,
        autoTopUpInternal = this and 0x04 != 0,
    )
