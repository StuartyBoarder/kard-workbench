package io.github.stuartyboarder.kardworkbench.emv.api

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PanMaskerTest {
    @Test
    fun `masks a valid PAN keeping first 6 and last 4`() {
        PanMasker.mask("4111111111111111") shouldBe "411111******1111"
    }

    @Test
    fun `preserves space separators`() {
        PanMasker.mask("Card 4111 1111 1111 1111 expires 12/28") shouldBe
            "Card 4111 11** **** 1111 expires 12/28"
    }

    @Test
    fun `preserves dash separators`() {
        PanMasker.mask("pan=5500-0000-0000-0004") shouldBe "pan=5500-00**-****-0004"
    }

    @Test
    fun `masks a 15 digit amex PAN`() {
        PanMasker.mask("378282246310005") shouldBe "378282*****0005"
    }

    @Test
    fun `masks multiple PANs in one string`() {
        val result = PanMasker.mask("a=4111111111111111 b=5500000000000004")

        result shouldBe "a=411111******1111 b=550000******0004"
    }

    @Test
    fun `masks PANs buried in hex data`() {
        val result = PanMasker.mask("70 15 57 13 41 11 11 11 11 11 11 11 D2 91 22 01 11 43 87 80 89 9F 1F")

        result shouldBe "70 15 57 13 41 11 11 ** ** ** 11 11 D2 91 22 01 11 43 87 80 89 9F 1F"
    }

    @Test
    fun `leaves 13 to 19 digit numbers that fail Luhn untouched`() {
        PanMasker.mask("Order 1234567890123 shipped") shouldBe "Order 1234567890123 shipped"
    }

    @Test
    fun `leaves short numbers untouched`() {
        PanMasker.mask("id=12345678 ts=2026-12-09 08:15") shouldBe "id=12345678 ts=2026-12-09 08:15"
    }

    @Test
    fun `leaves text without digits untouched`() {
        PanMasker.mask("nothing to see here") shouldBe "nothing to see here"
    }

    @Test
    fun `output length matches input length`() {
        val input = "Card 4111 1111 1111 1111 end"

        PanMasker.mask(input).length shouldBe input.length
    }

    @Test
    fun `masks all well known test PANs`() {
        listOf(
            "4111111111111111", // Visa
            "5500000000000004", // Mastercard
            "378282246310005", // Amex
            "6011111111111117", // Discover
        ).forEach { pan ->
            val masked = PanMasker.mask(pan)

            masked shouldBe pan.take(6) + "*".repeat(pan.length - 10) + pan.takeLast(4)
        }
    }
}
