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
internal object DateDecoder {
    private val dateEpoch = LocalDate(1997, 1, 1)
    private const val MAX_DATE_BITS = 0x3FFF
    private val dateTimeEpoch = LocalDateTime(2028, 11, 24, 20, 16)
    private const val DATE_TIME_SIGN_BIT = 0x800000
    private const val DATE_TIME_MODULUS = 0x1000000
    private const val MAX_DATE_TIME_BITS = 0xFFFFFF

    fun Int.decodeDate(): ItsoDate =
        if (this == 0) {
            ItsoDate.NeverExpires
        } else if (this in 1..MAX_DATE_BITS) {
            ItsoDate.Valid(date = dateEpoch.plus(toLong(), DateTimeUnit.DAY), rawBits = this)
        } else {
            ItsoDate.Invalid(rawBits = this)
        }

    fun Int.decodeDateTime(): ItsoDateTime =
        if (this !in 0..MAX_DATE_TIME_BITS) {
            ItsoDateTime.Invalid(rawBits = this)
        } else {
            val offsetMinutes =
                if (this and DATE_TIME_SIGN_BIT != 0) this - DATE_TIME_MODULUS else this
            ItsoDateTime.Valid(
                value =
                    dateTimeEpoch
                        .toInstant(TimeZone.UTC)
                        .plus(offsetMinutes, DateTimeUnit.MINUTE)
                        .toLocalDateTime(TimeZone.UTC),
                rawBits = this,
            )
        }
}
