package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.Gender
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16BitMap
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16IdFlags
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.Language
import io.github.stuartyboarder.kardworkbench.util.BitReader
import kotlinx.io.bytestring.ByteString

// ITSO TS 1000-2:2025-03, clause 6.2 and Table 10, defines the common IPE Dataset header.
// ITSO TS 1000-5:2025-03, clause 2.7 and Tables 22, 22a, 23 and 24, define TYP 16.
private const val BLOCK_SIZE = 4
private const val HOLDER_ID_MASK = 0xFFFFFFFFL

internal fun parseItsoIpeTyp16(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
    payload: ByteString,
): IpeTyp16ParseResult =
    try {
        parseItsoIpeTyp16Unchecked(entryIndex, entry, payload)
    } catch (exception: IllegalArgumentException) {
        malformed(exception.message ?: "malformed TYP 16 IPE")
    } catch (_: IndexOutOfBoundsException) {
        malformed("TYP 16 IPE is shorter than its declared data")
    }

private fun parseItsoIpeTyp16Unchecked(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
    payload: ByteString,
): IpeTyp16ParseResult {
    val reader = BitReader(payload)

    val lengthBlocks = reader.readBits(6)
    val dataLength = lengthBlocks * BLOCK_SIZE
    val bitMap = decodeBitMap(reader.readBits(6))
    val ipeFormatRevision = reader.readBits(4)
    require(ipeFormatRevision in 1..2) { "unsupported IPEFormatRevision $ipeFormatRevision" }

    val removeDate = reader.readBits(8)
    val cpicc = reader.readBits(16)
    val idFlags = decodeIdFlags(reader.readBits(8))
    val roundingFlagsEnable = reader.readBits(1) == 1
    reader.readBits(1) // RFU
    val passbackTimeMinutes = reader.readBits(6)
    val dateOfBirth = reader.readDateOfBirth()
    val languageCode = reader.readBits(8)
    val language = if (idFlags.uri) null else Language.fromCode(languageCode)
    val holderId = reader.readBits(32).toLong() and HOLDER_ID_MASK

    val roundingFlag = reader.readBits(1) == 1
    val roundingValueFlag = reader.readBits(1) == 1
    val entitlementStartDate = if (ipeFormatRevision == 2) reader.readItsoDate() else null
    val entitlementExpiryDate = reader.readItsoDate()
    if (ipeFormatRevision == 2) reader.readBits(2) // RFU

    val depositMethodOfPayment = reader.readPaymentMethod()
    val depositVatSalesTax = reader.readPercentage()
    val shellDepositMethodOfPayment = reader.readPaymentMethod()
    val shellDepositVatSalesTax = reader.readPercentage()
    val currencyByte = reader.readBits(8)
    val depositCurrency = Currency.fromNibble(currencyByte shr 4)
    val shellDepositCurrency = Currency.fromNibble(currencyByte and 0x0F)
    val depositAmount = reader.readBits(16)
    val shellDepositAmount = reader.readBits(16)
    val entitlementCode = reader.readBits(8)
    val concessionaryClass = reader.readBits(8)

    val secondaryHolderId =
        if (bitMap.secondaryHolderIdPresent) reader.readBits(32).toLong() and HOLDER_ID_MASK else null
    val forename = if (bitMap.holderNamePresent) reader.readName() else null
    val surname = if (bitMap.holderNamePresent) reader.readName() else null
    val halfDayOfWeek = if (bitMap.validityAreaPresent) reader.readBits(16) else null
    val validAtOrFrom =
        if (bitMap.validityAreaPresent) reader.readLocation("ValidAtOrFrom") else null
    val validTo = if (bitMap.validToPresent) reader.readLocation("ValidTo") else null
    val iin = reader.readPaddingAndIin(dataLength, bitMap.iinPresent)

    return IpeTyp16ParseResult.Success(
        ipe =
            IpeTyp16(
                entryIndex = entryIndex,
                entry = entry,
                formatRevision = ipeFormatRevision,
                ipeLengthBlocks = lengthBlocks,
                ipeBitMap = bitMap,
                removeDate = removeDate,
                cpicc = cpicc,
                idFlags = idFlags,
                roundingFlagsEnable = roundingFlagsEnable,
                passbackTimeMinutes = passbackTimeMinutes,
                dateOfBirth = dateOfBirth,
                language = language,
                holderId = holderId,
                roundingFlag = roundingFlag,
                roundingValueFlag = roundingValueFlag,
                entitlementStartDate = entitlementStartDate,
                entitlementExpiryDate = entitlementExpiryDate,
                depositMethodOfPayment = depositMethodOfPayment,
                depositVatSalesTax = depositVatSalesTax,
                shellDepositMethodOfPayment = shellDepositMethodOfPayment,
                shellDepositVatSalesTax = shellDepositVatSalesTax,
                depositCurrency = depositCurrency,
                shellDepositCurrency = shellDepositCurrency,
                depositAmount = depositAmount,
                shellDepositAmount = shellDepositAmount,
                entitlementCode = entitlementCode,
                concessionaryClass = concessionaryClass,
                secondaryHolderId = secondaryHolderId,
                forename = forename,
                surname = surname,
                halfDayOfWeek = halfDayOfWeek,
                validAtOrFrom = validAtOrFrom,
                validTo = validTo,
                iin = iin,
            ),
    )
}

private fun decodeBitMap(raw: Int) =
    IpeTyp16BitMap(
        raw = raw,
        iinPresent = raw and 0x01 != 0,
        secondaryHolderIdPresent = raw and 0x02 != 0,
        holderNamePresent = raw and 0x04 != 0,
        validityAreaPresent = raw and 0x08 != 0,
        validToPresent = raw and 0x10 != 0,
    )

private fun decodeIdFlags(raw: Int) =
    IpeTyp16IdFlags(
        raw = raw,
        personalised = raw and 0x80 != 0,
        gender = Gender.fromCode((raw shr 5) and 0x03),
        uri = raw and 0x10 != 0,
        companionAllowed = raw and 0x08 != 0,
        printTicket = raw and 0x04 != 0,
        depositRefundable = raw and 0x02 != 0,
        shellDepositRefundable = raw and 0x01 != 0,
    )

private fun malformed(detail: String) = IpeTyp16ParseResult.Failure(IpeParseFailureReason.MalformedData, detail)
