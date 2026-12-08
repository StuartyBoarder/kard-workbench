package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoDateDecoder.decodeDate
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoDateDecoder.decodeDateTime
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.jupiter.api.Test

class ItsoDateDecoderTest {
    @Test
    fun `decodes the first valid date after the epoch`() {
        // expect
        1.decodeDate() shouldBe
            ItsoDate.Valid(date = LocalDate(1997, 1, 2), rawBits = 1)
    }

    @Test
    fun `decodes a date from the card fixture`() {
        // expect
        0x1F3A.decodeDate() shouldBe
            ItsoDate.Valid(date = LocalDate(2018, 11, 21), rawBits = 0x1F3A)
    }

    @Test
    fun `decodes the largest valid date`() {
        // expect
        0x3FFF.decodeDate() shouldBe
            ItsoDate.Valid(date = LocalDate(2041, 11, 9), rawBits = 0x3FFF)
    }

    @Test
    fun `represents the zero sentinel as invalid`() {
        // expect: ITSO TS 1000-1 Table 3 maps zero to 10 November 2041, not a usable expiry
        0.decodeDate() shouldBe ItsoDate.Invalid(rawBits = 0)
    }

    @Test
    fun `represents an out of range date as invalid`() {
        // expect
        0x4000.decodeDate() shouldBe ItsoDate.Invalid(rawBits = 0x4000)
    }

    @Test
    fun `decodes the date time epoch`() {
        // expect
        0.decodeDateTime() shouldBe
            ItsoDateTime.Valid(value = LocalDateTime(2028, 11, 24, 20, 16), rawBits = 0)
    }

    @Test
    fun `decodes a positive date time offset`() {
        // expect
        0x112233.decodeDateTime() shouldBe
            ItsoDateTime.Valid(value = LocalDateTime(2031, 1, 13, 14, 43), rawBits = 0x112233)
    }

    @Test
    fun `decodes the largest positive date time offset`() {
        // expect
        0x7FFFFF.decodeDateTime() shouldBe
            ItsoDateTime.Valid(value = LocalDateTime(2044, 11, 6, 6, 23), rawBits = 0x7FFFFF)
    }

    @Test
    fun `decodes a negative date time offset`() {
        // expect
        0xFFFFFF.decodeDateTime() shouldBe
            ItsoDateTime.Valid(value = LocalDateTime(2028, 11, 24, 20, 15), rawBits = 0xFFFFFF)
    }

    @Test
    fun `decodes the most negative date time offset`() {
        // expect
        0x800000.decodeDateTime() shouldBe
            ItsoDateTime.Valid(value = LocalDateTime(2012, 12, 13, 10, 8), rawBits = 0x800000)
    }

    @Test
    fun `represents an out of range date time as invalid`() {
        // expect
        0x1000000.decodeDateTime() shouldBe
            ItsoDateTime.Invalid(rawBits = 0x1000000)
    }

    @Test
    fun `keeps the raw date bits as padded hex`() {
        // expect
        0x1F3A.decodeDate().rawHex shouldBe "1F3A"
        0.decodeDate().rawHex shouldBe "0000"
    }

    @Test
    fun `keeps the raw date time bits as padded hex`() {
        // expect
        0x112233.decodeDateTime().rawHex shouldBe "112233"
    }

    @Test
    fun `renders a decoded date with its raw value`() {
        // expect
        0x1F3A.decodeDate().toString() shouldBe "2018-11-21 (1F3A)"
    }

    @Test
    fun `renders an invalid date with its raw value`() {
        // expect
        0.decodeDate().toString() shouldBe "invalid (0000)"
    }

    @Test
    fun `renders a decoded date time with its raw value`() {
        // expect
        0x112233.decodeDateTime().toString() shouldBe "2031-01-13T14:43 (112233)"
    }
}
