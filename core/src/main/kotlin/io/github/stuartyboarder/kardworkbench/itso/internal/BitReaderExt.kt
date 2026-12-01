package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.DateOfBirth
import io.github.stuartyboarder.kardworkbench.itso.api.IpeHeader
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.Name
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.Percentage
import io.github.stuartyboarder.kardworkbench.util.BitReader

internal fun BitReader.readIpeHeader() =
    IpeHeader(
        readBits(6),
        readBits(6),
        readBits(4),
    )

internal fun BitReader.readItsoDate(): ItsoDate = ItsoDateDecoder.decodeDate(readBits(14))

internal fun BitReader.readDateOfBirth(): DateOfBirth? {
    val raw = readBcdDigits(8)
    if (raw.all { it == '0' }) return null

    val year = raw.substring(0, 4).toInt()
    val month = raw.substring(4, 6).toInt()
    val day = raw.substring(6, 8).toInt()
    val date =
        runCatching { java.time.LocalDate.of(year, month, day) }
            .getOrElse { throw IllegalArgumentException("invalid DateOfBirth $raw") }
    return DateOfBirth(year = date.year, month = date.monthValue, day = date.dayOfMonth, rawBcd = raw)
}

internal fun BitReader.readPaymentMethod(): PaymentMethod = PaymentMethod.fromCode(readBits(4))

internal fun BitReader.readPercentage() = Percentage(readBits(12))

internal fun BitReader.readName(): Name {
    val length = readBits(8)
    return Name(
        length = length,
        value = readBytes(length).toByteArray().toString(Charsets.ISO_8859_1),
    )
}

private const val LOCATION_LENGTH = 17

internal fun BitReader.readLocation(label: String): String {
    require(remainingBytes() >= LOCATION_LENGTH) { "$label exceeds the IPE data" }
    return buildString { repeat(LOCATION_LENGTH) { this.append(readHexByte()) } }
}

internal fun BitReader.readPaddingAndIin(
    dataLength: Int,
    iinPresent: Boolean,
): String? {
    this.readZeroPadding(if (iinPresent) dataLength - 3 else dataLength)
    return if (iinPresent) readIin() else null
}

private fun BitReader.readZeroPadding(endOffset: Int) {
    while (currentByteOffset() < endOffset) {
        val offset = currentByteOffset()
        require(readBits(8) == 0) { "padding byte $offset is not zero" }
    }
}

private fun BitReader.readIin(): String = readBcdDigits(6)
