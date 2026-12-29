package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.DateOfBirth
import io.github.stuartyboarder.kardworkbench.itso.api.IpeHeader
import io.github.stuartyboarder.kardworkbench.itso.api.LocData
import io.github.stuartyboarder.kardworkbench.itso.api.LocDefType
import io.github.stuartyboarder.kardworkbench.itso.api.Name
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.Percentage
import io.github.stuartyboarder.kardworkbench.util.BitReader
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

class BitReaderExtTest {
    @Test
    fun `reads an IPE header`() {
        // given
        val reader = BitReader(ByteString(0x51.toByte(), 0xC2.toByte()))

        // when
        val result = reader.readIpeHeader()

        // then
        result shouldBe IpeHeader(length = 20, bitMap = 0x1C, formatRevision = 2)
        result.byteLength shouldBe 80
    }

    @Test
    fun `reads a date of birth`() {
        // given
        val reader = BitReader(ByteString(0x19.toByte(), 0x80.toByte(), 0x05.toByte(), 0x17.toByte()))

        // when
        val result = reader.readDateOfBirth()

        // then
        result shouldBe DateOfBirth(year = 1980, month = 5, day = 17, rawBcd = "19800517")
    }

    @Test
    fun `treats an all-zero date of birth as absent`() {
        // given
        val reader = BitReader(ByteString(0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte()))

        // when
        val result = reader.readDateOfBirth()

        // then
        result.shouldBeNull()
    }

    @Test
    fun `reports an invalid calendar date of birth`() {
        // given
        val reader = BitReader(ByteString(0x19.toByte(), 0x80.toByte(), 0x00.toByte(), 0x17.toByte()))

        // when
        val exception = shouldThrow<IllegalArgumentException> { reader.readDateOfBirth() }

        // then
        exception.message shouldContain "invalid DateOfBirth 19800017"
    }

    @Test
    fun `reports an invalid bcd date of birth`() {
        // given
        val reader = BitReader(ByteString(0x19.toByte(), 0x8A.toByte(), 0x05.toByte(), 0x17.toByte()))

        // when / then
        shouldThrow<IllegalArgumentException> { reader.readDateOfBirth() }
    }

    @Test
    fun `reads a payment method nibble`() {
        // given
        val reader = BitReader(ByteString(0x10.toByte()))

        // when
        val result = reader.readPaymentMethod()

        // then
        result shouldBe PaymentMethod.Known.Cash
    }

    @Test
    fun `reads a percentage`() {
        // given
        val reader = BitReader(ByteString(0x80.toByte(), 0x20.toByte()))

        // when
        val result = reader.readPercentage()

        // then
        result shouldBe Percentage(2050)
    }

    @Test
    fun `reads a name`() {
        // given
        val reader = BitReader(ByteString(0x03.toByte(), 0x41.toByte(), 0x64.toByte(), 0x61.toByte()))

        // when
        val result = reader.readName()

        // then
        result shouldBe Name(length = 3, value = "Ada")
    }

    @Test
    fun `reads an empty name`() {
        // given
        val reader = BitReader(ByteString(0x00.toByte()))

        // when
        val result = reader.readName()

        // then
        result shouldBe Name(length = 0, value = "")
    }

    @Test
    fun `reports a name that exceeds the available bytes`() {
        // given
        val reader = BitReader(ByteString(0x03.toByte(), 0x41.toByte()))

        // when / then
        shouldThrow<IllegalArgumentException> { reader.readName() }
    }

    @Test
    fun `reads zero padding when no iin is present`() {
        // given
        val reader = BitReader(ByteString(0x00.toByte(), 0x00.toByte(), 0x00.toByte()))

        // when
        val result = reader.readPaddingAndIin(dataLength = 3, iinPresent = false)

        // then
        result.shouldBeNull()
        reader.hasRemaining() shouldBe false
    }

    @Test
    fun `reads zero padding and an iin`() {
        // given
        val reader = BitReader(ByteString(0x00.toByte(), 0x63.toByte(), 0x35.toByte(), 0x97.toByte()))

        // when
        val result = reader.readPaddingAndIin(dataLength = 4, iinPresent = true)

        // then
        result shouldBe "633597"
    }

    @Test
    fun `reports non-zero padding`() {
        // given
        val reader = BitReader(ByteString(0x01.toByte(), 0x00.toByte(), 0x00.toByte()))

        // when
        val exception =
            shouldThrow<IllegalArgumentException> {
                reader.readPaddingAndIin(dataLength = 3, iinPresent = false)
            }

        // then
        exception.message shouldContain "Non-zero padding byte in 010000"
    }

    @Test
    fun `reports an invalid iin`() {
        // given
        val reader = BitReader(ByteString(0x00.toByte(), 0x63.toByte(), 0x3A.toByte(), 0x97.toByte()))

        // when / then
        shouldThrow<IllegalArgumentException> {
            reader.readPaddingAndIin(dataLength = 4, iinPresent = true)
        }
    }

    @ParameterizedTest
    @MethodSource("loc1TestData")
    fun `reads a loc1`(
        loc1Data: String,
        expectedLocDefType: LocDefType,
        expectedPayload: LocData,
    ) {
        // given
        val reader = BitReader(loc1Data.hexToByteString())

        // when
        val result = reader.readLoc1()

        // then
        assertSoftly(result) {
            locDefType shouldBe expectedLocDefType
            data shouldBe expectedPayload
        }
    }

    companion object {
        @JvmStatic
        fun loc1TestData(): Stream<Arguments> =
            Stream.of(
                arguments(
                    "CA0401020304",
                    LocDefType.BUS_FARE_STAGE_TYPE_1,
                    LocData.BusFareStageType1(ByteString(0x01, 0x02, 0x03), 0x04),
                ),
                arguments("CB0430313233", LocDefType.SHORT_RAIL_NLC, LocData.ShortRailNlc("0123")),
                arguments("CE0404523278", LocDefType.NAPTAN_CODE, LocData.NaptanCode("04523278")),
                arguments("CB023031", LocDefType.SHORT_RAIL_NLC, LocData.RawBytes(ByteString(0x30, 0x31))),
                arguments("CE020452", LocDefType.NAPTAN_CODE, LocData.RawBytes(ByteString(0x04, 0x52))),
                arguments("FF0100", LocDefType.NULL, LocData.RawBytes(ByteString(0x00))),
            )
    }
}
