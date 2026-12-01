package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.DateOfBirth
import io.github.stuartyboarder.kardworkbench.itso.api.Gender
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16BitMap
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16IdFlags
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.Language
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.Percentage
import io.github.stuartyboarder.kardworkbench.itso.api.ipeBuilder
import kotlinx.io.bytestring.ByteString

// ITSO TS 1000-2:2025-03, clause 6.2 and Table 10, defines the common IPE Dataset header.
// ITSO TS 1000-5:2025-03, clause 2.7 and Tables 22, 22a, 23 and 24, define TYP 16.
private const val BLOCK_SIZE = 4
private const val BIT_MAP_RFU = 0x20
private const val MIN_IFR1_DATA_BYTES = 31
private const val MIN_IFR2_DATA_BYTES = 29
private const val MAX_NAME_LENGTH = 39
private const val LOCATION_LENGTH = 17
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
    return IpeTyp16ParseResult.Success(
        ipeBuilder(entryIndex, entry) {
            val lengthBlocks = reader.readBits(6)
            val dataLength = lengthBlocks * BLOCK_SIZE
            ipeLengthBlocks = lengthBlocks
            val bitMap = decodeBitMap(reader.readBits(6))
            ipeBitMap = bitMap
            val ipeFormatRevision = reader.readBits(4)
            require(ipeFormatRevision in 1..2) { "unsupported IPEFormatRevision $ipeFormatRevision" }
            this.formatRevision = ipeFormatRevision

            removeDate = reader.readBits(8)
            cpicc = reader.readBits(16)
            val decodedIdFlags = decodeIdFlags(reader.readBits(8))
            idFlags = decodedIdFlags
            roundingFlagsEnable = reader.readBits(1) == 1
            reader.readBits(1) // RFU
            passbackTimeMinutes = reader.readBits(6)
            dateOfBirth = readDateOfBirth(reader)
            val languageCode = reader.readBits(8)
            language = if (decodedIdFlags.uri) null else Language.fromCode(languageCode)
            holderId = reader.readBits(32).toLong() and HOLDER_ID_MASK

            roundingFlag = reader.readBits(1) == 1
            roundingValueFlag = reader.readBits(1) == 1
            entitlementStartDate = if (formatRevision == 2) decodeDate(reader) else null
            entitlementExpiryDate = decodeDate(reader)
            if (formatRevision == 2) reader.readBits(2) // RFU

            depositMethodOfPayment = readPaymentMethod(reader)
            depositVatSalesTax = readPercentage(reader)
            shellDepositMethodOfPayment = readPaymentMethod(reader)
            shellDepositVatSalesTax = readPercentage(reader)
            val currencyByte = reader.readBits(8)
            depositCurrency = Currency.fromNibble(currencyByte shr 4)
            shellDepositCurrency = Currency.fromNibble(currencyByte and 0x0F)
            depositAmount = reader.readBits(16)
            shellDepositAmount = reader.readBits(16)
            entitlementCode = reader.readBits(8)
            concessionaryClass = reader.readBits(8)

            if (bitMap.secondaryHolderIdPresent) {
                secondaryHolderId = reader.readBits(32).toLong() and HOLDER_ID_MASK
            }

            if (bitMap.holderNamePresent) {
                val parsedForename = readName(reader)
                forenameLength = parsedForename.length
                forename = parsedForename.value

                val parsedSurname = readName(reader)
                surnameLength = parsedSurname.length
                surname = parsedSurname.value
            }

            if (bitMap.validityAreaPresent) {
                halfDayOfWeek = reader.readBits(16)
                validAtOrFrom = readLocation(reader, "ValidAtOrFrom")
            }
            if (bitMap.validToPresent) {
                validTo = readLocation(reader, "ValidTo")
            }

            iin = readPaddingAndIin(reader, dataLength, bitMap.iinPresent)
        }.build(),
    )
}

private data class Offsets(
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

private fun decodeDate(reader: BitReader): ItsoDate = ItsoDateDecoder.decodeDate(reader.readBits(14))

private fun readDateOfBirth(reader: BitReader): DateOfBirth? {
    val raw = reader.readHexDigits(8)
    require(raw.all { it in '0'..'9' }) { "invalid DateOfBirth $raw" }
    if (raw.all { it == '0' }) return null

    val year = raw.substring(0, 4).toInt()
    val month = raw.substring(4, 6).toInt()
    val day = raw.substring(6, 8).toInt()
    val date =
        runCatching { java.time.LocalDate.of(year, month, day) }
            .getOrElse { throw IllegalArgumentException("invalid DateOfBirth $raw") }
    return DateOfBirth(year = date.year, month = date.monthValue, day = date.dayOfMonth, rawBcd = raw)
}

private fun readPaymentMethod(reader: BitReader): PaymentMethod = PaymentMethod.fromCode(reader.readBits(4))

private fun readPercentage(reader: BitReader) = Percentage(reader.readBits(12))

private data class Name(
    val length: Int,
    val value: String,
)

private fun readName(reader: BitReader): Name {
    val length = reader.readBits(8)
    return Name(
        length = length,
        value = reader.readBytes(length).toByteArray().toString(Charsets.ISO_8859_1),
    )
}

private fun readLocation(
    reader: BitReader,
    label: String,
): String {
    require(reader.remainingBytes() >= LOCATION_LENGTH) { "$label exceeds the IPE data" }
    return buildString { repeat(LOCATION_LENGTH) { append(reader.readHexByte()) } }
}

private fun readPaddingAndIin(
    reader: BitReader,
    dataLength: Int,
    iinPresent: Boolean,
): String? {
    readZeroPadding(reader, if (iinPresent) dataLength - 3 else dataLength)
    if (iinPresent) {
        reader.seek(dataLength - 3)
        return readIin(reader)
    } else {
        return null
    }
}

private fun readZeroPadding(
    reader: BitReader,
    endOffset: Int,
) {
    while (reader.currentByteOffset() < endOffset) {
        val offset = reader.currentByteOffset()
        require(reader.readBits(8) == 0) { "padding byte $offset is not zero" }
    }
}

private fun readIin(reader: BitReader): String {
    val raw = reader.readHexDigits(6)
    require(raw.all { it in '0'..'9' }) { "invalid IIN $raw" }
    return raw
}

private fun BitReader.readHexDigits(count: Int): String =
    buildString {
        repeat(count) {
            val digit = readBits(4)
            append(if (digit in 0..9) ('0'.code + digit).toChar() else ('A'.code + digit - 10).toChar())
        }
    }

private fun malformed(detail: String) = IpeTyp16ParseResult.Failure(IpeParseFailureReason.MalformedData, detail)
