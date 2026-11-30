package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.ItsoCurrency
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateOfBirth
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoGender
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeTyp16BitMap
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeTyp16IdFlags
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoLanguage
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoPaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoPercentage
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
): ItsoIpeTyp16ParseResult =
    try {
        parseItsoIpeTyp16Unchecked(entryIndex, entry, payload)
    } catch (exception: IllegalArgumentException) {
        malformed(exception.message ?: "malformed TYP 16 IPE")
    } catch (exception: IndexOutOfBoundsException) {
        malformed("TYP 16 IPE is shorter than its declared data")
    }

private fun parseItsoIpeTyp16Unchecked(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
    payload: ByteString,
): ItsoIpeTyp16ParseResult {
    if (payload.size < 2) {
        return failure(ItsoIpeParseFailureReason.InvalidLength, "IPE header requires 2 bytes")
    }

    val header = BitReader(payload)
    val lengthBlocks = header.readBits(6)
    val bitMapRaw = header.readBits(6)
    val formatRevision = header.readBits(4)

    if (formatRevision != 1 && formatRevision != 2) {
        return failure(
            ItsoIpeParseFailureReason.UnsupportedFormatRevision,
            "unsupported IPEFormatRevision $formatRevision",
        )
    }
    if (bitMapRaw and BIT_MAP_RFU != 0) {
        return failure(ItsoIpeParseFailureReason.InvalidBitMap, "reserved IPEBitMap bit is set")
    }

    val dataLength = lengthBlocks * BLOCK_SIZE
    val minimumLength = if (formatRevision == 1) MIN_IFR1_DATA_BYTES else MIN_IFR2_DATA_BYTES
    if (lengthBlocks == 0 || dataLength > payload.size) {
        return failure(
            ItsoIpeParseFailureReason.InvalidLength,
            "declared IPELength $lengthBlocks blocks exceeds ${payload.size} payload bytes",
        )
    }
    if (dataLength < minimumLength) {
        return failure(
            ItsoIpeParseFailureReason.InvalidLength,
            "declared IPELength $lengthBlocks blocks is too small",
        )
    }

    // Tables 22 and 22a: IFR 1 places the start date at byte 16.25 and RFU at byte 19.75;
    // IFR 2 places only the expiry date at byte 16.25. The remaining mandatory elements
    // start at byte 20 and byte 18 respectively.
    val offsets =
        if (formatRevision == 1) {
            Offsets(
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
            Offsets(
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

    val bitMap = decodeBitMap(bitMapRaw)
    val reader = BitReader(payload.substring(0, dataLength))
    reader.seek(2)

    return ItsoIpeTyp16ParseResult.Success(
        ipeBuilder(entryIndex, entry) {
            this.formatRevision = formatRevision
            this.ipeLengthBlocks = lengthBlocks
            ipeBitMap = bitMap

            removeDate = reader.readBits(8)
            cpicc = reader.readBits(16)
            val decodedIdFlags = decodeIdFlags(reader.readBits(8))
            idFlags = decodedIdFlags
            roundingFlagsEnable = reader.readBits(1) == 1
            roundingFlagsRfu = reader.readBits(1) == 1
            passbackTimeMinutes = reader.readBits(6)
            dateOfBirth = readDateOfBirth(reader)
            val languageCode = reader.readBits(8)
            language = if (decodedIdFlags.uri) null else ItsoLanguage.fromCode(languageCode)
            holderId = reader.readBits(32).toLong() and HOLDER_ID_MASK

            roundingFlag = reader.readBits(1) == 1
            roundingValueFlag = reader.readBits(1) == 1
            entitlementStartDate = if (formatRevision == 1) decodeDate(reader) else null
            entitlementExpiryDate = decodeDate(reader)
            formatRfu = if (formatRevision == 1) reader.readBits(2) else null

            depositMethodOfPayment = readPaymentMethod(reader)
            depositVatSalesTax = readPercentage(reader)
            shellDepositMethodOfPayment = readPaymentMethod(reader)
            shellDepositVatSalesTax = readPercentage(reader)
            val currencyByte = reader.readBits(8)
            depositCurrency = ItsoCurrency.fromNibble(currencyByte shr 4)
            shellDepositCurrency = ItsoCurrency.fromNibble(currencyByte and 0x0F)
            depositAmount = reader.readBits(16)
            shellDepositAmount = reader.readBits(16)
            entitlementCode = reader.readBits(8)
            concessionaryClass = reader.readBits(8)
            require(reader.currentByteOffset() == offsets.secondaryHolderId) {
                "mandatory TYP 16 data ends at byte ${reader.currentByteOffset()}"
            }

            if (bitMap.secondaryHolderIdPresent) {
                secondaryHolderId = reader.readBits(32).toLong() and HOLDER_ID_MASK
            }

            if (bitMap.holderNamePresent) {
                reader.seek(offsets.forenameLength)
                val parsedForename = readName(reader, offsets.forename, "forename")
                forenameLength = parsedForename.length
                forename = parsedForename.value

                reader.seek(offsets.surnameLength)
                val parsedSurname = readName(reader, offsets.surname, "surname")
                surnameLength = parsedSurname.length
                surname = parsedSurname.value
            }

            if (bitMap.validityAreaPresent) {
                reader.seek(offsets.halfDayOfWeek)
                halfDayOfWeek = reader.readBits(16)
                reader.seek(offsets.validAtOrFrom)
                validAtOrFrom = readLocation(reader, "ValidAtOrFrom")
            }
            if (bitMap.validToPresent) {
                reader.seek(offsets.validTo)
                validTo = readLocation(reader, "ValidTo")
            }

            val (paddingByteCount, parsedIin) =
                readPaddingAndIin(reader, dataLength, offsets.iin, bitMap.iinPresent)
            paddingBytes = paddingByteCount
            iin = parsedIin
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
    ItsoIpeTyp16BitMap(
        raw = raw,
        iinPresent = raw and 0x01 != 0,
        secondaryHolderIdPresent = raw and 0x02 != 0,
        holderNamePresent = raw and 0x04 != 0,
        validityAreaPresent = raw and 0x08 != 0,
        validToPresent = raw and 0x10 != 0,
    )

private fun decodeIdFlags(raw: Int) =
    ItsoIpeTyp16IdFlags(
        raw = raw,
        personalised = raw and 0x80 != 0,
        gender =
            when ((raw shr 5) and 0x03) {
                0x02 -> ItsoGender.Male
                0x01 -> ItsoGender.Female
                0x03 -> ItsoGender.NotSpecified
                else -> ItsoGender.NotKnown
            },
        uri = raw and 0x10 != 0,
        companionAllowed = raw and 0x08 != 0,
        printTicket = raw and 0x04 != 0,
        depositRefundable = raw and 0x02 != 0,
        shellDepositRefundable = raw and 0x01 != 0,
    )

private fun decodeDate(reader: BitReader): ItsoDate = ItsoDateDecoder.decodeDate(reader.readBits(14))

private fun readDateOfBirth(reader: BitReader): ItsoDateOfBirth? {
    val raw = reader.readHexDigits(8)
    require(raw.all { it in '0'..'9' }) { "invalid DateOfBirth $raw" }
    if (raw.all { it == '0' }) return null

    val year = raw.substring(0, 4).toInt()
    val month = raw.substring(4, 6).toInt()
    val day = raw.substring(6, 8).toInt()
    val date =
        runCatching { java.time.LocalDate.of(year, month, day) }
            .getOrElse { throw IllegalArgumentException("invalid DateOfBirth $raw") }
    return ItsoDateOfBirth(year = date.year, month = date.monthValue, day = date.dayOfMonth, rawBcd = raw)
}

private fun readPaymentMethod(reader: BitReader): ItsoPaymentMethod = ItsoPaymentMethod.fromCode(reader.readBits(4))

private fun readPercentage(reader: BitReader) = ItsoPercentage(reader.readBits(12))

private data class Name(
    val length: Int,
    val value: String,
)

private fun readName(
    reader: BitReader,
    valueOffset: Int,
    label: String,
): Name {
    val length = reader.readBits(8)
    require(valueOffset + length <= reader.currentByteOffset() + reader.remainingBytes()) {
        "$label length $length exceeds the IPE data"
    }
    require(length <= MAX_NAME_LENGTH) { "$label length $length exceeds $MAX_NAME_LENGTH bytes" }
    reader.seek(valueOffset)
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
    iinOffset: Int,
    iinPresent: Boolean,
): Pair<Int, String?> {
    var paddingBytes = readZeroPadding(reader, if (iinPresent) iinOffset else dataLength)
    val iin =
        if (iinPresent) {
            reader.seek(iinOffset)
            readIin(reader).also { paddingBytes += readZeroPadding(reader, dataLength) }
        } else {
            null
        }
    require(reader.currentByteOffset() == dataLength) {
        "TYP 16 data ends at byte ${reader.currentByteOffset()} rather than $dataLength"
    }
    return paddingBytes to iin
}

private fun readZeroPadding(
    reader: BitReader,
    endOffset: Int,
): Int {
    var count = 0
    while (reader.currentByteOffset() < endOffset) {
        val offset = reader.currentByteOffset()
        require(reader.readBits(8) == 0) { "padding byte $offset is not zero" }
        count++
    }
    return count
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

private fun failure(
    reason: ItsoIpeParseFailureReason,
    detail: String,
) = ItsoIpeTyp16ParseResult.Failure(reason, detail)

private fun malformed(detail: String) = ItsoIpeTyp16ParseResult.Failure(ItsoIpeParseFailureReason.MalformedData, detail)
