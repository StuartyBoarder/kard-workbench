package io.github.stuartyboarder.kardworkbench.itso.internal

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Test

class TlvTest {
    @Test
    fun `parses a primitive with a single byte tag`() {
        // expect
        "8403AABBCC".hexToByteString().parseTlv() shouldBe listOf(Tlv("84", "AABBCC".hexToByteString()))
    }

    @Test
    fun `parses a primitive with a two byte tag`() {
        // expect
        "9F0201FF".hexToByteString().parseTlv() shouldBe listOf(Tlv("9F02", "FF".hexToByteString()))
    }

    @Test
    fun `parses a long form length`() {
        // expect
        "8181020304".hexToByteString().parseTlv() shouldBe listOf(Tlv("81", "0304".hexToByteString()))
    }

    @Test
    fun `parses children of a constructed tag`() {
        // expect
        "6F0D840BA0000002164954534F2D31".hexToByteString().parseTlv() shouldBe
            listOf(
                Tlv(
                    "6F",
                    "840BA0000002164954534F2D31".hexToByteString(),
                    listOf(Tlv("84", "A0000002164954534F2D31".hexToByteString())),
                ),
            )
    }

    @Test
    fun `skips zero padding before an object`() {
        // expect
        "008403AABBCC".hexToByteString().parseTlv() shouldBe listOf(Tlv("84", "AABBCC".hexToByteString()))
    }

    @Test
    fun `stops at malformed trailing data`() {
        // expect
        "8401AA84".hexToByteString().parseTlv() shouldBe listOf(Tlv("84", "AA".hexToByteString()))
    }

    @Test
    fun `returns no entries for empty input`() {
        // expect
        "".hexToByteString().parseTlv().shouldBeEmpty()
    }
}
