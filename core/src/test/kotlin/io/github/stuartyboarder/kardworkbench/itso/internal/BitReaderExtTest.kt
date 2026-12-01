package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.DateOfBirth
import io.github.stuartyboarder.kardworkbench.itso.api.IpeHeader
import io.github.stuartyboarder.kardworkbench.itso.api.Name
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.Percentage
import io.github.stuartyboarder.kardworkbench.util.BitReader
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString
import org.junit.jupiter.api.Test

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
    fun `reads a location`() {
        // given
        val bytes = ByteArray(17) { (it + 1).toByte() }
        val reader = BitReader(ByteString(*bytes))

        // when
        val result = reader.readLocation("ValidAtOrFrom")

        // then
        result shouldBe "0102030405060708090A0B0C0D0E0F1011"
    }

    @Test
    fun `reports a location that exceeds the available bytes`() {
        // given
        val bytes = ByteArray(16) { (it + 1).toByte() }
        val reader = BitReader(ByteString(*bytes))

        // when
        val exception = shouldThrow<IllegalArgumentException> { reader.readLocation("ValidAtOrFrom") }

        // then
        exception.message shouldContain "ValidAtOrFrom exceeds the IPE data"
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
        exception.message shouldContain "padding byte 0 is not zero"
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
}
