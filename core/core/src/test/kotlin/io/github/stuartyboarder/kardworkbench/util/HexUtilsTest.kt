package io.github.stuartyboarder.kardworkbench.util

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class HexUtilsTest {
    @Test
    fun `integer is rendered as zero padded uppercase hex`() {
        2.toPaddedHex(2) shouldBe "02"
        0x0102.toPaddedHex(4) shouldBe "0102"
        255.toPaddedHex(2) shouldBe "FF"
    }

    @Test
    fun `byte is rendered as uppercase hex`() {
        0xFF.toByte().toHex() shouldBe "FF"
    }

    @Test
    fun `byte array is rendered as uppercase hex`() {
        byteArrayOf(0x00, 0x2A, 0xFF.toByte()).toHex() shouldBe "002AFF"
    }
}
