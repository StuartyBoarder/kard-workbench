package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22Flags
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22IdentityDocument
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22IdentityDocumentType
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22ValueFlags
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentAmount
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecord
import io.github.stuartyboarder.kardworkbench.util.BitReader
import kotlinx.io.bytestring.ByteString

internal fun List<ByteString>.parseIpeTyp22(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
): IpeTyp22 {
    val reader = BitReader(first())

    val header = reader.readIpeHeader()
    require(header.formatRevision in 1..3) { "unsupported IPEFormatRevision ${header.formatRevision}" }
    val bitMap = header.bitMap.decodeIpeTyp22BitMap(header.formatRevision)
    val ifr = header.formatRevision

    val removeDate = reader.readBits(8)
    val productRetailer = reader.readBits(16)
    val typ22Flags = reader.readBits(16).decodeIpeTyp22Flags(ifr)
    reader.readBits(2) // RFU
    val passbackTimeMinutes = reader.readBits(6)
    val issueDate = reader.readItsoDate()
    val expiryTime = reader.readBits(11)
    reader.readBits(1) // RFU
    val autoRenewQuantity = reader.readBits(6)
    val classCode = reader.readBits(3)
    val validityCode = reader.readBits(5)

    var validityStartDts: ItsoDateTime? = null
    var validityStartDate: ItsoDate? = null
    var validityStartTime: Int? = null
    if (ifr == 3) {
        reader.readBits(2) // RFU
        validityStartDate = reader.readItsoDate()
        reader.readBits(5) // RFU
        validityStartTime = reader.readBits(11)
    } else {
        validityStartDts = reader.readItsoDateTime()
    }

    val promotionCode = reader.readBits(8)
    val validOnDayCode = reader.readBits(8)
    val partySizeAdult = reader.readBits(8)
    val partySizeChild = reader.readBits(8)
    val partySizeConcession = reader.readBits(8)
    reader.readBits(4) // RFU

    val amountPaidCurrency = Currency.fromNibble(reader.readBits(4))
    val amountPaidValue =
        if (ifr == 1) {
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

    val cpicc = if (bitMap.cpiccPresent) reader.readBits(16) else null

    var passDuration: Int? = null
    var passDurationCode: Int? = null
    var expiryDateSpDuration: Int? = null
    var routeCode: ByteString? = null
    var validAtOrFrom: Loc1? = null
    var validTo: Loc1? = null
    var identityDocument: IpeTyp22IdentityDocument? = null

    when (ifr) {
        1 -> {
            if (bitMap.validAtOrFromPresent) validAtOrFrom = reader.readLoc1()
            if (bitMap.validToPresent) validTo = reader.readLoc1()
            if (bitMap.passDurationPresent) passDuration = reader.readBits(8)
        }
        2 -> {
            if (bitMap.passDurationPresent) passDuration = reader.readBits(8)
            if (bitMap.routeCodePresent) routeCode = reader.readBytes(5)
            if (bitMap.validAtOrFromPresent) validAtOrFrom = reader.readLoc1()
            if (bitMap.validToPresent) validTo = reader.readLoc1()
        }
        else -> {
            if (bitMap.passDurationPresent) {
                passDurationCode = reader.readBits(4)
                passDuration = reader.readBits(12)
                expiryDateSpDuration = reader.readBits(16)
            }
            if (bitMap.routeCodePresent) routeCode = reader.readBytes(5)
            if (bitMap.validAtOrFromPresent) validAtOrFrom = reader.readLoc1()
            if (bitMap.validToPresent) validTo = reader.readLoc1()
            if (bitMap.identityDocumentPresent) {
                val identityDocumentType = reader.readBits(3)
                val identityDocumentLength = reader.readBits(5)
                identityDocument =
                    IpeTyp22IdentityDocument(
                        rawType = identityDocumentType,
                        type = IpeTyp22IdentityDocumentType.fromCode(identityDocumentType),
                        length = identityDocumentLength,
                        value = reader.readBytes(identityDocumentLength),
                    )
            }
        }
    }

    val iin = reader.readPaddingAndIin(header.byteLength, bitMap.iinPresent)

    val valueRecordDataGroups =
        if (entry.valueGroupPresent) {
            drop(1).map {
                it.parseValueRecordDataGroup(entry, ifr + 8)
            }
        } else {
            null
        }

    return IpeTyp22(
        entryIndex = entryIndex,
        entry = entry,
        ipeHeader = header,
        removeDate = removeDate,
        productRetailer = productRetailer,
        typ22Flags = typ22Flags,
        passbackTimeMinutes = passbackTimeMinutes,
        issueDate = issueDate,
        expiryTime = expiryTime,
        autoRenewQuantity = autoRenewQuantity,
        classCode = classCode,
        validityCode = validityCode,
        validityStartDts = validityStartDts,
        validityStartDate = validityStartDate,
        validityStartTime = validityStartTime,
        promotionCode = promotionCode,
        validOnDayCode = validOnDayCode,
        partySizeAdult = partySizeAdult,
        partySizeChild = partySizeChild,
        partySizeConcession = partySizeConcession,
        amountPaid = amountPaid,
        cpicc = cpicc,
        passDuration = passDuration,
        passDurationCode = passDurationCode,
        expiryDateSpDuration = expiryDateSpDuration,
        routeCode = routeCode,
        validAtOrFrom = validAtOrFrom,
        validTo = validTo,
        identityDocument = identityDocument,
        iin = iin,
        valueRecordDataGroups = valueRecordDataGroups,
    )
}

internal fun ByteString.parseIpeTyp22ValueRecord(): ValueRecord {
    val reader = BitReader(this)
    val common = reader.readValueRecordCommon()
    val numberRemainingPasses = reader.readBits(6)
    val typ22ValueFlags = reader.readBits(6).decodeIpeTyp22ValueFlags()
    val expiryDateSp = reader.readItsoDate()
    val expiryDateCurrent = reader.readItsoDate()

    return IpeTyp22ValueRecord(
        transactionType = common.transactionType,
        transactionSequenceNumber = common.transactionSequenceNumber,
        dateTimeStamp = common.dateTimeStamp,
        isamIdModifier = common.isamIdModifier,
        actionSequenceNumber = common.actionSequenceNumber,
        numberRemainingPasses = numberRemainingPasses,
        typ22ValueFlags = typ22ValueFlags,
        expiryDateSp = expiryDateSp,
        expiryDateCurrent = expiryDateCurrent,
    )
}

private data class IpeTyp22BitMap(
    val iinPresent: Boolean,
    val routeCodePresent: Boolean,
    val validAtOrFromPresent: Boolean,
    val validToPresent: Boolean,
    val passDurationPresent: Boolean,
    val identityDocumentPresent: Boolean,
    val cpiccPresent: Boolean,
)

private fun Int.decodeIpeTyp22BitMap(ifr: Int): IpeTyp22BitMap {
    require(this and 0x20 == 0) { "unsupported IPEBitMap ${toString(16).uppercase()}" }
    return IpeTyp22BitMap(
        iinPresent = this and 0x01 != 0,
        routeCodePresent = ifr != 1 && this and 0x02 != 0,
        validAtOrFromPresent = this and 0x02 != 0,
        validToPresent = this and (if (ifr == 1) 0x04 else 0x02) != 0,
        passDurationPresent = this and 0x08 != 0,
        identityDocumentPresent = ifr == 3 && this and 0x04 != 0,
        cpiccPresent = this and 0x10 != 0,
    )
}

private fun Int.decodeIpeTyp22Flags(ifr: Int) =
    IpeTyp22Flags(
        raw = this,
        transferable = this and 0x0001 != 0,
        printTicket = this and 0x0020 != 0,
        printReceipt = this and 0x0040 != 0,
        treatmentOfExpiredSp = if (ifr == 3) this and 0x0080 != 0 else null,
        offPeakOnly = this and 0x0100 != 0,
        validAmWeekdays = this and 0x0200 != 0,
        validPmWeekdays = this and 0x0400 != 0,
        validAmSaturdays = this and 0x0800 != 0,
        validPmSaturdays = this and 0x1000 != 0,
        validAmSundays = this and 0x2000 != 0,
        validPmSundays = this and 0x4000 != 0,
        validPublicHoliday = this and 0x8000 != 0,
    )

private fun Int.decodeIpeTyp22ValueFlags() =
    IpeTyp22ValueFlags(
        raw = this,
        autoRenewEnabled = this and 0x01 != 0,
        storedTicketsEnabled = this and 0x02 != 0,
    )
