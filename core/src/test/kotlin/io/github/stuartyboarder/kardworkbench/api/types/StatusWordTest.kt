package io.github.stuartyboarder.kardworkbench.api.types

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class StatusWordTest {
    @ParameterizedTest
    @CsvSource(
        value =
            [
                "9000,true",
                "9100,true",
                "91AF,true",
                "6982,false",
                "6A82,false",
                "6A83,false",
            ],
    )
    fun `maps known status words from integers`(
        hexSw: String,
        expectedSuccess: Boolean,
    ) {
        // expect
        val status = StatusWord.fromInt(hexSw.toInt(16))
        status.sw shouldBe hexSw.toInt(16)
        status.isSuccess shouldBe expectedSuccess
    }

    @Test
    fun `maps 91AF to the desfire additional frame`() {
        // expect
        StatusWord.fromInt(0x91AF) shouldBe StatusWord.DesfireAdditionalFrame
    }

    @ParameterizedTest
    @ValueSource(strings = ["9101", "919D", "91A0", "91AE", "91F0", "91FF"])
    fun `treats other desfire words as failures`(hexSw: String) {
        // expect
        val raw = hexSw.toInt(16)
        val status = StatusWord.fromInt(raw)
        status.sw shouldBe raw
        status.isSuccess shouldBe false
    }

    @ParameterizedTest
    @ValueSource(strings = ["0000", "1234", "FFFF"])
    fun `preserves the raw value of unknown status words`(hexSw: String) {
        // expect
        val raw = hexSw.toInt(16)
        StatusWord.fromInt(raw).sw shouldBe raw
    }

    @Test
    fun `keeps distinct unknown status words distinct`() {
        // expect
        StatusWord.fromInt(0x0000) shouldNotBe StatusWord.fromInt(0xFFFF)
    }
}
