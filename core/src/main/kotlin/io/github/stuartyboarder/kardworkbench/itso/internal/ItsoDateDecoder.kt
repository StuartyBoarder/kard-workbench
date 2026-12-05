package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

// ITSO TS 1000-1:2025-03, Table 3 (DATE) and clause 6 / Annex A (DTS).
// ITSO TS 1000-2:2025-03, Tables 1, 9 and 16, define the card bit fields.
internal object ItsoDateDecoder {
    private val dateEpoch = LocalDate(1997, 1, 1)
    private const val MAX_DATE_BITS = 0x3FFF
    private val dateTimeEpoch = LocalDateTime(2028, 11, 24, 20, 16)
    private const val DATE_TIME_SIGN_BIT = 0x800000
    private const val DATE_TIME_MODULUS = 0x1000000
    private const val MAX_DATE_TIME_BITS = 0xFFFFFF

    fun decodeDate(bits: Int): ItsoDate =
        if (bits in 1..MAX_DATE_BITS) {
            ItsoDate.Valid(date = dateEpoch.plus(bits.toLong(), DateTimeUnit.DAY), rawBits = bits)
        } else {
            ItsoDate.Invalid(rawBits = bits)
        }

    fun decodeDateTime(bits: Int): ItsoDateTime =
        if (bits !in 0..MAX_DATE_TIME_BITS) {
            ItsoDateTime.Invalid(rawBits = bits)
        } else {
            val offsetMinutes =
                if (bits and DATE_TIME_SIGN_BIT != 0) bits - DATE_TIME_MODULUS else bits
            ItsoDateTime.Valid(
                value =
                    dateTimeEpoch
                        .toInstant(TimeZone.UTC)
                        .plus(offsetMinutes, DateTimeUnit.MINUTE)
                        .toLocalDateTime(TimeZone.UTC),
                rawBits = bits,
            )
        }
}
