package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentAmount
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordDataGroup
import io.github.stuartyboarder.kardworkbench.util.BitReader
import kotlinx.io.bytestring.ByteString

internal fun parseIpeTyp23(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
    payload: List<ByteString>,
): IpeTyp23 {
    val reader = BitReader(payload.first())

    val header = reader.readIpeHeader()
    require(header.formatRevision in 1..3) { "unsupported IPEFormatRevision ${header.formatRevision}" }
    val bitMap = decodeIpeTyp23BitMap(header.bitMap, header.formatRevision)

    val removeDate = reader.readBits(8)
    val productRetailer = reader.readBits(16)
    val typ23Flags = reader.readBits(8)
    reader.readBits(2) // RFU
    val passbackTimeMinutes = reader.readBits(6)
    reader.readBits(2) // RFU
    val issueDate = reader.readItsoDate()
    val validityStartDts =
        if (header.formatRevision == 3) {
            ItsoDateDecoder.decodeDateTime(reader.readBits(24))
        } else {
            null
        }
    val validityCode = reader.readBits(5)
    val expiryTime = reader.readBits(11)
    reader.readBits(5) // RFU
    val classCode = reader.readBits(3)
    val partySizeAdult = reader.readBits(8)
    val partySizeChild = reader.readBits(8)
    val partySizeConcession = reader.readBits(8)
    reader.readBits(4) // RFU

    val amountPaidCurrency = Currency.fromNibble(reader.readBits(4))
    val amountPaidValue =
        if (header.formatRevision == 1) {
            reader.readBits(16).toLong()
        } else {
            reader.readBits(32).toLong()
        }
    val amountPaidMethodOfPayment = reader.readPaymentMethod()
    val amountPaidVatSalesTax = reader.readPercentage()
    val amountPaid =
        PaymentAmount(
            amount = amountPaidValue,
            currency = amountPaidCurrency,
            methodOfPayment = amountPaidMethodOfPayment,
            vatSalesTax = amountPaidVatSalesTax,
        )

    val photocardNumber = reader.readBits(32).toLong()
    val promotionCode = reader.readBits(8)
    val cpicc = reader.readBits(16)
    val autoRenewQuantity =
        if (header.formatRevision == 3) {
            reader.readBits(8)
        } else {
            null
        }

    val typ23Mode: Int?
    val maxTransfers: Int?
    val timeLimit: Int?
    val valueOfRideJourney: Long?
    val valueOfRideJourneyCurrencyCode: Currency?
    if (bitMap.optionalGroupPresent) {
        reader.readBits(4) // RFU
        typ23Mode = reader.readBits(4)
        maxTransfers = reader.readBits(8)
        timeLimit = reader.readBits(8)
        valueOfRideJourney =
            if (header.formatRevision == 3) {
                reader.readBits(32).toLong()
            } else {
                reader.readBits(16).toLong()
            }
        reader.readBits(4) // RFU
        valueOfRideJourneyCurrencyCode = Currency.fromNibble(reader.readBits(4))
    } else {
        typ23Mode = null
        maxTransfers = null
        timeLimit = null
        valueOfRideJourney = null
        valueOfRideJourneyCurrencyCode = null
    }

    val routeCode = if (bitMap.routeCodePresent) reader.readBytes(5) else null
    val origin1 = if (bitMap.origin1Present) reader.readLoc1() else null
    val destination1 = if (bitMap.destination1Present) reader.readLoc1() else null

    val iin = reader.readPaddingAndIin(header.byteLength, bitMap.iinPresent)

    val valueRecordDataGroups =
        if (entry.valueGroupPresent) {
            val valueRecordDataGroups = mutableListOf<ValueRecordDataGroup>()
            payload.drop(1).forEach {
                valueRecordDataGroups.add(parseValueRecordDataGroup(entry, it))
            }
            valueRecordDataGroups
        } else {
            null
        }

    return IpeTyp23(
        entryIndex = entryIndex,
        entry = entry,
        ipeHeader = header,
        removeDate = removeDate,
        productRetailer = productRetailer,
        typ23Flags = typ23Flags,
        passbackTimeMinutes = passbackTimeMinutes,
        issueDate = issueDate,
        validityStartDts = validityStartDts,
        validityCode = validityCode,
        expiryTime = expiryTime,
        classCode = classCode,
        partySizeAdult = partySizeAdult,
        partySizeChild = partySizeChild,
        partySizeConcession = partySizeConcession,
        amountPaid = amountPaid,
        photocardNumber = photocardNumber,
        promotionCode = promotionCode,
        cpicc = cpicc,
        autoRenewQuantity = autoRenewQuantity,
        typ23Mode = typ23Mode,
        maxTransfers = maxTransfers,
        timeLimit = timeLimit,
        valueOfRideJourney = valueOfRideJourney,
        valueOfRideJourneyCurrencyCode = valueOfRideJourneyCurrencyCode,
        routeCode = routeCode,
        origin1 = origin1,
        destination1 = destination1,
        iin = iin,
        valueRecordDataGroups = valueRecordDataGroups,
    )
}

internal fun parseIpeTyp23ValueRecord(data: ByteString): ValueRecord {
    val reader = BitReader(data)
    val transactionType = reader.readBits(4)
    val transactionSequenceNumber = reader.readBits(12)
    val dateTimeStamp = reader.readItsoDateTime()
    val isamIdModifier = reader.readBytes(4)
    val actionSequenceNumber = reader.readByte().toInt() and 0xFF
    val countRemainingRidesJourneys = reader.readByte().toInt() and 0xFF
    val countTransfers = reader.readByte().toInt() and 0xFF
    val typ23ValueFlags = reader.readByte().toInt() and 0xFF

    return IpeTyp23ValueRecord(
        transactionType = transactionType,
        transactionSequenceNumber = transactionSequenceNumber,
        dateTimeStamp = dateTimeStamp,
        isamIdModifier = isamIdModifier,
        actionSequenceNumber = actionSequenceNumber,
        countRemainingRidesJourneys = countRemainingRidesJourneys,
        countTransfers = countTransfers,
        typ23ValueFlags = typ23ValueFlags,
    )
}

private data class IpeTyp23BitMap(
    val iinPresent: Boolean,
    val destination1Present: Boolean,
    val origin1Present: Boolean,
    val routeCodePresent: Boolean,
    val optionalGroupPresent: Boolean,
)

private fun decodeIpeTyp23BitMap(
    raw: Int,
    ifr: Int,
) = IpeTyp23BitMap(
    iinPresent = raw and 0x01 != 0,
    destination1Present = raw and 0x02 != 0,
    origin1Present =
        if (ifr == 1) {
            raw and 0x04 != 0
        } else {
            raw and 0x02 != 0
        },
    routeCodePresent =
        if (ifr == 1) {
            false
        } else {
            raw and 0x02 != 0
        },
    optionalGroupPresent = raw and 0x08 != 0,
)
