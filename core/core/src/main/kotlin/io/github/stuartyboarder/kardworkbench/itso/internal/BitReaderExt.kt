package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.DateOfBirth
import io.github.stuartyboarder.kardworkbench.itso.api.Gender
import io.github.stuartyboarder.kardworkbench.itso.api.IpeHeader
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16IdFlags
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1
import io.github.stuartyboarder.kardworkbench.itso.api.Loc2
import io.github.stuartyboarder.kardworkbench.itso.api.LocData
import io.github.stuartyboarder.kardworkbench.itso.api.LocDefType
import io.github.stuartyboarder.kardworkbench.itso.api.Name
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.Percentage
import io.github.stuartyboarder.kardworkbench.itso.api.TransactionType
import io.github.stuartyboarder.kardworkbench.itso.api.ValueGroupHeader
import io.github.stuartyboarder.kardworkbench.itso.internal.DateDecoder.decodeDate
import io.github.stuartyboarder.kardworkbench.itso.internal.DateDecoder.decodeDateTime
import io.github.stuartyboarder.kardworkbench.util.BitReader
import io.github.stuartyboarder.kardworkbench.util.toHex
import kotlinx.datetime.LocalDate
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString

internal fun BitReader.readIpeHeader() =
    IpeHeader(
        readBits(6),
        readBits(6),
        readBits(4),
    )

internal fun BitReader.readValueGroupHeader() =
    ValueGroupHeader(
        readBits(6),
        readBits(6),
        readBits(4),
    )

internal fun BitReader.readItsoDate(): ItsoDate = readBits(14).decodeDate()

internal fun BitReader.readItsoDateTime(): ItsoDateTime = readBits(24).decodeDateTime()

internal fun BitReader.readDateOfBirth(): DateOfBirth? {
    val raw = readBcdDigits(8)
    if (raw.all { it == '0' }) return null

    return runCatching {
        val year = raw.substring(0, 4).toInt()
        val month = raw.substring(4, 6).toInt()
        val day = raw.substring(6, 8).toInt()
        LocalDate(year, month, day)
        DateOfBirth(year = year, month = month, day = day, rawBcd = raw)
    }.getOrElse { e ->
        throw IllegalArgumentException("invalid DateOfBirth $raw", e)
    }
}

// ITSO TS 1000-2:2025-03, Table 45 / TS 1000-5:2025-03, Table 24/24a: flag ID N maps to bit N.
internal fun Int.decodeIpeIdFlags() =
    IpeTyp16IdFlags(
        raw = this,
        personalised = this and 0x01 != 0,
        gender = Gender.fromCode((this shr 1) and 0x03),
        uri = this and 0x08 != 0,
        companionAllowed = this and 0x10 != 0,
        printTicket = this and 0x20 != 0,
        depositRefundable = this and 0x40 != 0,
        shellDepositRefundable = this and 0x80 != 0,
    )

internal fun BitReader.readPaymentMethod(): PaymentMethod = PaymentMethod.fromCode(readBits(4))

internal fun BitReader.readPercentage() = Percentage(readBits(12))

internal fun BitReader.readName(): Name {
    val length = readBits(8)
    return Name(
        length = length,
        value = readBytes(length).toByteArray().toString(Charsets.ISO_8859_1),
    )
}

internal fun BitReader.readPaddingAndIin(
    dataLength: Int,
    iinPresent: Boolean,
): String? {
    val paddingEnd = if (iinPresent) dataLength - 3 else dataLength
    val padding = readBytes(paddingEnd - currentByteOffset())
    require((0 until padding.size).all { padding[it] == 0.toByte() }) {
        "Non-zero padding byte in ${padding.toHex()}"
    }

    return if (iinPresent) readBcdDigits(6) else null
}

internal fun BitReader.readLoc1(): Loc1 {
    val locDefType = LocDefType.fromCode(readByte().toInt() and 0xFF)
    val length = readByte().toInt() and 0xFF
    val rawData = readBytes(length)
    val payload = rawData.parseLocData(locDefType)
    return Loc1(locDefType, payload)
}

internal fun BitReader.readLoc2(): Loc2 {
    val bytes = readBytes(7)
    val locDefType = LocDefType.fromCode(bytes[0].toInt() and 0xFF)
    val rawData = bytes.substring(1)
    val payload = rawData.parseLocData(locDefType)
    return Loc2(locDefType, payload)
}

private fun ByteString.parseLocData(locDefType: LocDefType): LocData =
    when (locDefType) {
        LocDefType.BUS_FARE_STAGE_TYPE_1 -> {
            LocData.BusFareStageType1(substring(0, 3), this[3])
        }
        LocDefType.SHORT_RAIL_NLC -> {
            if (size < 4) LocData.RawBytes(this) else LocData.ShortRailNlc(substring(0, 4).decodeToString())
        }
        LocDefType.NAPTAN_CODE -> {
            if (size < 4) LocData.RawBytes(this) else LocData.NaptanCode(substring(0, 4).toHex())
        }
        else -> {
            LocData.RawBytes(this)
        }
    }

internal fun BitReader.readTransactionType() = TransactionType.fromCode(readBits(4))
