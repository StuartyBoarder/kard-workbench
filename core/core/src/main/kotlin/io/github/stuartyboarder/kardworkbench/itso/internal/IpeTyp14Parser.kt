package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp14
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentAmount
import io.github.stuartyboarder.kardworkbench.util.BitReader
import kotlinx.io.bytestring.ByteString

private const val HOLDER_ID_MASK = 0xFFFFFFFFL
private const val RFU_BIT_MAP_MASK = 0x30

// ITSO TS 1000-5:2025-03, clause 2.6, Tables 20, 20a, 21 and 21a: IFR 1 and 2 use 4-byte blocks.
// IFR 1 is deprecated; IFR 2 adds EntitlementStartDate and widens the RFU field before the deposit
// from 4 to 6 bits.
internal fun ByteString.parseIpeTyp14(
    entryIndex: Int,
    entry: DirectoryEntry.Ipe,
): IpeTyp14 {
    val reader = BitReader(this)

    val header = reader.readIpeHeader()
    require(header.formatRevision in 1..2) { "unsupported IPEFormatRevision ${header.formatRevision}" }
    val bitMap = header.bitMap.decodeIpeTyp14BitMap()

    val removeDate = reader.readBits(8)
    val cpicc = reader.readBits(16)
    val idFlags = reader.readBits(8).decodeIpeIdFlags()
    val roundingFlagsEnable = reader.readBits(1) == 1
    reader.readBits(1) // RFU
    val passbackTimeMinutes = reader.readBits(6)
    val holderId = reader.readBits(32).toLong() and HOLDER_ID_MASK

    val roundingFlag = reader.readBits(1) == 1
    val roundingValueFlag = reader.readBits(1) == 1
    val entitlementStartDate = if (header.formatRevision == 2) reader.readItsoDate() else null
    val entitlementExpiryDate = reader.readItsoDate()
    reader.readBits(if (header.formatRevision == 2) 6 else 4) // RFU

    val depositCurrency = Currency.fromNibble(reader.readBits(4))
    val depositMethodOfPayment = reader.readPaymentMethod()
    val depositVatSalesTax = reader.readPercentage()
    val depositAmount = reader.readBits(16).toLong()

    val entitlementCode = reader.readBits(8)
    val concessionaryClass = reader.readBits(8)

    val secondaryHolderId =
        if (bitMap.secondaryHolderIdPresent) reader.readBits(32).toLong() and HOLDER_ID_MASK else null
    val halfDayOfWeek = if (bitMap.validityAreaPresent) reader.readBits(16) else null
    val validAtOrFrom = if (bitMap.validityAreaPresent) reader.readLoc1() else null
    val validTo = if (bitMap.validToPresent) reader.readLoc1() else null
    require(header.byteLength >= reader.currentByteOffset()) {
        "IPE length ${header.byteLength} is shorter than its data elements"
    }
    val iin = reader.readPaddingAndIin(header.byteLength, bitMap.iinPresent)

    return IpeTyp14(
        entryIndex = entryIndex,
        entry = entry,
        ipeHeader = header,
        removeDate = removeDate,
        cpicc = cpicc,
        idFlags = idFlags,
        roundingFlagsEnable = roundingFlagsEnable,
        passbackTimeMinutes = passbackTimeMinutes,
        holderId = holderId,
        roundingFlag = roundingFlag,
        roundingValueFlag = roundingValueFlag,
        entitlementStartDate = entitlementStartDate,
        entitlementExpiryDate = entitlementExpiryDate,
        deposit =
            PaymentAmount(
                amount = depositAmount,
                currency = depositCurrency,
                methodOfPayment = depositMethodOfPayment,
                vatSalesTax = depositVatSalesTax,
            ),
        entitlementCode = entitlementCode,
        concessionaryClass = concessionaryClass,
        secondaryHolderId = secondaryHolderId,
        halfDayOfWeek = halfDayOfWeek,
        validAtOrFrom = validAtOrFrom,
        validTo = validTo,
        iin = iin,
    )
}

private data class IpeTyp14BitMap(
    val iinPresent: Boolean,
    val secondaryHolderIdPresent: Boolean,
    val validityAreaPresent: Boolean,
    val validToPresent: Boolean,
)

private fun Int.decodeIpeTyp14BitMap(): IpeTyp14BitMap {
    require(this and RFU_BIT_MAP_MASK == 0) { "unsupported IPEBitMap ${toString(16).uppercase()}" }
    return IpeTyp14BitMap(
        iinPresent = this and 0x01 != 0,
        secondaryHolderIdPresent = this and 0x02 != 0,
        validityAreaPresent = this and 0x04 != 0,
        validToPresent = this and 0x08 != 0,
    )
}
