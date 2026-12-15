package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.util.toHex
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class APDUTest {
    @Nested
    inner class TestFromComponents {
        @Test
        fun `formats a case 1 command as hex`() {
            // expect
            APDU.fromComponents(0x00, 0xA4, 0x00, 0x00).toHexString() shouldBe "00 A4 00 00"
        }

        @Test
        fun `formats a case 2 command as hex`() {
            // expect
            APDU.fromComponents(0x00, 0xB0, 0x00, 0x00, le = 0x10).toHexString() shouldBe "00 B0 00 00 10"
        }

        @Test
        fun `formats a case 3 command as hex`() {
            // expect
            APDU.fromComponents(0x00, 0xA4, 0x00, 0x00, ByteString(0x3F, 0x00)).toHexString() shouldBe
                "00 A4 00 00 02 3F00"
        }

        @Test
        fun `formats a case 4 command as hex`() {
            // expect
            APDU.fromComponents(0x00, 0xA4, 0x04, 0x00, ByteString(0x12, 0x34), 0x00).toHexString() shouldBe
                "00 A4 04 00 02 1234 00"
        }

        @Test
        fun `treats empty data as null data`() {
            // expect
            APDU.fromComponents(0x00, 0xA4, 0x00, 0x00, ByteString()).toHexString() shouldBe "00 A4 00 00"
        }

        @Test
        fun `uses the supplied separator`() {
            // expect
            APDU.fromComponents(0x00, 0xA4, 0x00, 0x00).toHexString(":") shouldBe "00:A4:00:00"
        }

        @Test
        fun `emits a case 1 command as bytes`() {
            // expect
            APDU.fromComponents(0x00, 0xA4, 0x00, 0x00).bytes shouldBe
                ByteString(0x00, 0xA4.toByte(), 0x00, 0x00)
        }

        @Test
        fun `emits a case 4 command as bytes`() {
            // expect
            APDU.fromComponents(0x00, 0xA4, 0x04, 0x00, ByteString(0x12, 0x34), 0x00).bytes shouldBe
                ByteString(0x00, 0xA4.toByte(), 0x04, 0x00, 0x02, 0x12, 0x34, 0x00)
        }

        @Test
        fun `builds from int components with high bits`() {
            // expect
            assertSoftly(
                APDU.fromComponents(
                    cla = 0x90,
                    ins = 0xBD,
                    p1 = 0xFF,
                    p2 = 0x80,
                    data = ByteString(0xAA.toByte(), 0xBB.toByte()),
                    le = 0x00,
                ),
            ) {
                cla shouldBe 0x90.toUByte()
                ins shouldBe 0xBD.toUByte()
                p1 shouldBe 0xFF.toUByte()
                p2 shouldBe 0x80.toUByte()
                data?.toHex() shouldBe "AABB"
                le shouldBe 0x00.toUByte()
            }
        }

        @ParameterizedTest
        @CsvSource(
            value = [
                "-1,0,0,0,cla",
                "256,0,0,0,cla",
                "0,-1,0,0,ins",
                "0,256,0,0,ins",
                "0,0,-1,0,p1",
                "0,0,256,0,p1",
                "0,0,0,-1,p2",
                "0,0,0,256,p2",
            ],
        )
        fun `rejects out of range components`(
            cla: Int,
            ins: Int,
            p1: Int,
            p2: Int,
            field: String,
        ) {
            // expect
            val exception = shouldThrow<IllegalArgumentException> { APDU.fromComponents(cla, ins, p1, p2) }
            exception.message shouldContain field
        }

        @Test
        fun `rejects out of range data`() {
            // expect
            val exception =
                shouldThrow<IllegalArgumentException> {
                    APDU.fromComponents(
                        0,
                        0,
                        0,
                        0,
                        data = "00".repeat(256).hexToByteString(),
                        le = 0,
                    )
                }
            exception.message shouldBe "data must be at most 255 bytes but was 256"
        }

        @ParameterizedTest
        @CsvSource(value = ["-1", "256"])
        fun `rejects out of range le`(le: Int) {
            // expect
            val exception = shouldThrow<IllegalArgumentException> { APDU.fromComponents(0, 0, 0, 0, le = le) }
            exception.message shouldContain "le"
        }
    }

    @Nested
    inner class TestFromHex {
        @Test
        fun `parses hex text at the boundary`() {
            // expect
            APDU.fromHex("00", "A4", "04", "00", "1234", "00").toHexString() shouldBe "00 A4 04 00 02 1234 00"
        }

        @ParameterizedTest
        @ValueSource(strings = ["", " ", "  "])
        fun `treats blank le text as no le`(le: String) {
            // expect
            APDU.fromHex("00", "82", "02", "81", "1122334455667788", le).toHexString("") shouldBe
                "00820281081122334455667788"
        }

        @ParameterizedTest
        @CsvSource(
            value = [
                "00,A4,01,02,0303,04,00A4010202030304",
                "00,A4,01,02,,,00A40102",
                "00,A4,01,02,0303,,00A40102020303",
                "00,A4,01,02,,04,00A4010204",
            ],
        )
        fun `builds from hex components`(
            cla: String,
            ins: String,
            p1: String,
            p2: String,
            data: String?,
            le: String?,
            hex: String,
        ) {
            // expect
            APDU.fromHex(cla, ins, p1, p2, data, le).toHexString("") shouldBe hex
        }
    }

    @Nested
    inner class TestBuildSelectCommand {
        @ParameterizedTest
        @CsvSource(value = ["3F00", "0000", "0006"])
        fun `builds a select command`(fid: String) {
            // expect
            assertSoftly(APDU.buildSelectCommand(fid)) {
                cla shouldBe 0x00.toUByte()
                ins shouldBe 0xA4.toUByte()
                p1 shouldBe 0x00.toUByte()
                p2 shouldBe 0x00.toUByte()
                data?.toHex() shouldBe fid
                le shouldBe 0x00.toUByte()
            }
        }
    }

    @Nested
    inner class TestBuildReadBinaryCommand {
        @ParameterizedTest
        @CsvSource(value = ["0,0,00,00,00", "255,255,00,FF,FF", "256,255,01,00,FF"])
        fun `builds a read binary command`(
            offset: Int,
            length: Int,
            expectedP1: String,
            expectedP2: String,
            expectedLe: String,
        ) {
            // expect
            assertSoftly(APDU.buildReadBinaryCommand(offset, length)) {
                cla shouldBe 0x00.toUByte()
                ins shouldBe 0xB0.toUByte()
                p1 shouldBe expectedP1.unsignedByte()
                p2 shouldBe expectedP2.unsignedByte()
                data shouldBe null
                le shouldBe expectedLe.unsignedByte()
            }
        }

        @Test
        fun `rejects read binary command with offset outside valid range`() {
            // expect
            val exception = shouldThrow<IllegalArgumentException> { APDU.buildReadBinaryCommand(65536, 0) }
            exception.message shouldContain "offset must be in 0...0xFFFF"
        }

        @Test
        fun `rejects read binary command with le outside valid range`() {
            // expect
            val exception = shouldThrow<IllegalArgumentException> { APDU.buildReadBinaryCommand(0, 256) }
            exception.message shouldContain "le"
        }
    }

    @Nested
    inner class TestBuildReadRecordCommand {
        @ParameterizedTest
        @CsvSource(value = ["1,0,01,04", "32,1,20,0C", "255,31,FF,FC"])
        fun `builds a read record command`(
            record: Int,
            sfi: Int,
            expectedP1: String,
            expectedP2: String,
        ) {
            // expect
            assertSoftly(APDU.buildReadRecordCommand(record, sfi)) {
                cla shouldBe 0x00.toUByte()
                ins shouldBe 0xB2.toUByte()
                p1 shouldBe expectedP1.unsignedByte()
                p2 shouldBe expectedP2.unsignedByte()
                data shouldBe null
                le shouldBe 0x00.toUByte()
            }
        }

        @Test
        fun `rejects read record command outside record range`() {
            // expect
            val exception = shouldThrow<IllegalArgumentException> { APDU.buildReadRecordCommand(256, 31) }
            exception.message shouldBe "Record 256 must be in 1..255"
        }

        @Test
        fun `rejects read record command outside sfi range`() {
            // expect
            val exception = shouldThrow<IllegalArgumentException> { APDU.buildReadRecordCommand(1, 32) }
            exception.message shouldBe "SFI 32 must be in 0..31"
        }
    }

    private fun String.unsignedByte(): UByte = toInt(16).toUByte()
}
