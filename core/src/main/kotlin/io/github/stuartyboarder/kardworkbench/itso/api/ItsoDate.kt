package io.github.stuartyboarder.kardworkbench.itso.api

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * An ITSO DATE data element, used by the shell and IPE expiry fields.
 *
 * ITSO TS 1000-2:2025-03, Tables 1 and 9, code these fields as 14-bit DATE values.
 * EN 1545-1:2015 clause 6.16 defines DateStamp as days relative to 1 January
 * 1997 (day 0), so values 1..16383 decode to 2 January 1997..9 November 2041.
 *
 * ITSO TS 1000-1:2025-03, Table 3, overrides zero to mean 10 November 2041 - a
 * far-future sentinel rather than a usable expiry. That sentinel, and any value
 * outside the 14-bit range, is represented as [Invalid] with its raw bits kept.
 */
sealed interface ItsoDate {
    val rawBits: Int

    val rawHex: String
        get() = rawBits.toString(16).uppercase().padStart(4, '0')

    data class Valid(
        val date: LocalDate,
        override val rawBits: Int,
    ) : ItsoDate {
        override fun toString(): String = "$date ($rawHex)"
    }

    data class Invalid(
        override val rawBits: Int,
    ) : ItsoDate {
        override fun toString(): String = "invalid ($rawHex)"
    }
}

/**
 * An ITSO DTS (DateTimeStamp) data element, used by the directory log entry.
 *
 * ITSO TS 1000-2:2025-03, Table 16, codes this field as a three-byte DTS value.
 * ITSO TS 1000-1:2025-03, clause 6 and Annex A, define DTS as a signed 24-bit
 * count of minutes from 24 November 2028 at 20:16. Negative values use two's
 * complement and every 24-bit value is a valid timestamp; [Invalid] is only
 * reached if a caller supplies a value wider than 24 bits.
 */
sealed interface ItsoDateTime {
    val rawBits: Int

    val rawHex: String
        get() = rawBits.toString(16).uppercase().padStart(6, '0')

    data class Valid(
        val value: LocalDateTime,
        override val rawBits: Int,
    ) : ItsoDateTime {
        override fun toString(): String = "$value ($rawHex)"
    }

    data class Invalid(
        override val rawBits: Int,
    ) : ItsoDateTime {
        override fun toString(): String = "invalid ($rawHex)"
    }
}
