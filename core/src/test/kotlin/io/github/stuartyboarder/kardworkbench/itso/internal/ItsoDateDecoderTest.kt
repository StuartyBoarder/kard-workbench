package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ItsoDateDecoderTest {
    @Test
    fun `decodes the first valid date after the epoch`() {
        // expect
        ItsoDateDecoder.decodeDate(1) shouldBe
            ItsoDate.Valid(date = LocalDate.of(1997, 1, 2), rawBits = 1)
    }

    @Test
    fun `decodes a date from the card fixture`() {
        // expect
        ItsoDateDecoder.decodeDate(0x1F3A) shouldBe
            ItsoDate.Valid(date = LocalDate.of(2018, 11, 21), rawBits = 0x1F3A)
    }

    @Test
    fun `decodes the largest valid date`() {
        // expect
        ItsoDateDecoder.decodeDate(0x3FFF) shouldBe
            ItsoDate.Valid(date = LocalDate.of(2041, 11, 9), rawBits = 0x3FFF)
    }

    @Test
    fun `represents the zero sentinel as invalid`() {
        // expect: ITSO TS 1000-1 Table 3 maps zero to 10 November 2041, not a usable expiry
        ItsoDateDecoder.decodeDate(0) shouldBe ItsoDate.Invalid(rawBits = 0)
    }

    @Test
    fun `represents an out of range date as invalid`() {
        // expect
        ItsoDateDecoder.decodeDate(0x4000) shouldBe ItsoDate.Invalid(rawBits = 0x4000)
    }

    @Test
    fun `decodes the date time epoch`() {
        // expect
        ItsoDateDecoder.decodeDateTime(0) shouldBe
            ItsoDateTime.Valid(value = LocalDateTime.of(2028, 11, 24, 20, 16), rawBits = 0)
    }

    @Test
    fun `decodes a positive date time offset`() {
        // expect
        ItsoDateDecoder.decodeDateTime(0x112233) shouldBe
            ItsoDateTime.Valid(value = LocalDateTime.of(2031, 1, 13, 14, 43), rawBits = 0x112233)
    }

    @Test
    fun `decodes the largest positive date time offset`() {
        // expect
        ItsoDateDecoder.decodeDateTime(0x7FFFFF) shouldBe
            ItsoDateTime.Valid(value = LocalDateTime.of(2044, 11, 6, 6, 23), rawBits = 0x7FFFFF)
    }

    @Test
    fun `decodes a negative date time offset`() {
        // expect
        ItsoDateDecoder.decodeDateTime(0xFFFFFF) shouldBe
            ItsoDateTime.Valid(value = LocalDateTime.of(2028, 11, 24, 20, 15), rawBits = 0xFFFFFF)
    }

    @Test
    fun `decodes the most negative date time offset`() {
        // expect
        ItsoDateDecoder.decodeDateTime(0x800000) shouldBe
            ItsoDateTime.Valid(value = LocalDateTime.of(2012, 12, 13, 10, 8), rawBits = 0x800000)
    }

    @Test
    fun `represents an out of range date time as invalid`() {
        // expect
        ItsoDateDecoder.decodeDateTime(0x1000000) shouldBe
            ItsoDateTime.Invalid(rawBits = 0x1000000)
    }

    @Test
    fun `keeps the raw date bits as padded hex`() {
        // expect
        ItsoDateDecoder.decodeDate(0x1F3A).rawHex shouldBe "1F3A"
        ItsoDateDecoder.decodeDate(0).rawHex shouldBe "0000"
    }

    @Test
    fun `keeps the raw date time bits as padded hex`() {
        // expect
        ItsoDateDecoder.decodeDateTime(0x112233).rawHex shouldBe "112233"
    }

    @Test
    fun `renders a decoded date with its raw value`() {
        // expect
        ItsoDateDecoder.decodeDate(0x1F3A).toString() shouldBe "2018-11-21 (1F3A)"
    }

    @Test
    fun `renders an invalid date with its raw value`() {
        // expect
        ItsoDateDecoder.decodeDate(0).toString() shouldBe "invalid (0000)"
    }

    @Test
    fun `renders a decoded date time with its raw value`() {
        // expect
        ItsoDateDecoder.decodeDateTime(0x112233).toString() shouldBe "2031-01-13T14:43 (112233)"
    }
}
