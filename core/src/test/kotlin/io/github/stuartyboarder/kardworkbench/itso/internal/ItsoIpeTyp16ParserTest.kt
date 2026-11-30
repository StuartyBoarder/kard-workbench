package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.ItsoCurrency
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoGender
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeTyp16
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeTyp16BitMap
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeTyp16IdFlags
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoPaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoPercentage
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.LocalDate

private fun parseTyp16(payload: ByteString) =
    parseItsoIpeTyp16(entryIndex = TYP16_ENTRY_INDEX, entry = typ16IpeEntry(), payload = payload)

class ItsoIpeTyp16ParserTest {
    @Test
    fun `builds a typ 16 model from accumulated fields`() {
        // given
        val entry = typ16IpeEntry()
        val expiry = ItsoDate.Valid(date = LocalDate.of(2002, 6, 24), rawBits = 0x07D0)
        val builder =
            ItsoIpeTyp16.Builder(3, entry).apply {
                formatRevision = 2
                ipeLengthBlocks = 8
                ipeBitMap =
                    ItsoIpeTyp16BitMap(
                        raw = 0,
                        iinPresent = false,
                        secondaryHolderIdPresent = false,
                        holderNamePresent = false,
                        validityAreaPresent = false,
                        validToPresent = false,
                    )
                removeDate = 255
                cpicc = 0x1234
                idFlags =
                    ItsoIpeTyp16IdFlags(
                        raw = 0,
                        personalised = false,
                        gender = ItsoGender.NotKnown,
                        uri = false,
                        companionAllowed = false,
                        printTicket = false,
                        depositRefundable = false,
                        shellDepositRefundable = false,
                    )
                roundingFlagsEnable = true
                roundingFlagsRfu = false
                passbackTimeMinutes = 15
                holderId = 0x01020304L
                roundingFlag = true
                roundingValueFlag = true
                entitlementExpiryDate = expiry
                depositMethodOfPayment = ItsoPaymentMethod.Known.Unspecified
                depositVatSalesTax = ItsoPercentage(0)
                shellDepositMethodOfPayment = ItsoPaymentMethod.Known.Unspecified
                shellDepositVatSalesTax = ItsoPercentage(0)
                depositCurrency = ItsoCurrency.fromNibble(0)
                shellDepositCurrency = ItsoCurrency.fromNibble(0)
                depositAmount = 1234
                shellDepositAmount = 99
                entitlementCode = 15
                concessionaryClass = 25
                forename = "Ada"
                paddingBytes = 3
            }

        // when
        val result = builder.build()

        // then
        assertSoftly {
            result.entryIndex shouldBe 3
            result.entry shouldBe entry
            result.formatRevision shouldBe 2
            result.entitlementExpiryDate shouldBe expiry
            result.forename shouldBe "Ada"
        }
    }

    @Test
    fun `requires mandatory fields to be set before building`() {
        // given
        val builder = ItsoIpeTyp16.Builder(3, typ16IpeEntry())

        // when
        val exception = shouldThrow<IllegalArgumentException> { builder.build() }

        // then
        exception.message shouldContain "formatRevision"
    }

    @Test
    fun `parses an ifr 2 ipe with every optional element present`() {
        // when
        val result = parseTyp16(typ16Ifr2AllOptional())

        // then
        assertSoftly {
            val parsed = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Success>().ipe
            parsed.entryIndex shouldBe TYP16_ENTRY_INDEX
            parsed.entry.type shouldBe 16
            parsed.formatRevision shouldBe 2
            parsed.ipeLengthBlocks shouldBe 38
            parsed.ipeBitMap.raw shouldBe 0x1F
            parsed.ipeBitMap.iinPresent shouldBe true
            parsed.ipeBitMap.secondaryHolderIdPresent shouldBe true
            parsed.ipeBitMap.holderNamePresent shouldBe true
            parsed.ipeBitMap.validityAreaPresent shouldBe true
            parsed.ipeBitMap.validToPresent shouldBe true
            parsed.removeDate shouldBe 255
            parsed.cpicc shouldBe 0x1234
            parsed.idFlags.personalised shouldBe true
            parsed.idFlags.gender shouldBe ItsoGender.Male
            parsed.idFlags.uri shouldBe false
            parsed.idFlags.companionAllowed shouldBe true
            parsed.idFlags.printTicket shouldBe false
            parsed.idFlags.depositRefundable shouldBe true
            parsed.idFlags.shellDepositRefundable shouldBe false
            parsed.roundingFlagsEnable shouldBe true
            parsed.roundingFlagsRfu shouldBe false
            parsed.passbackTimeMinutes shouldBe 15
            parsed.dateOfBirth?.localDate shouldBe LocalDate.of(1980, 5, 17)
            parsed.dateOfBirth?.toString() shouldBe "1980-05-17"
            parsed.language?.isoCode shouldBe "en"
            parsed.language?.code shouldBe 44
            parsed.holderId shouldBe 0x01020304L
            parsed.roundingFlag shouldBe true
            parsed.roundingValueFlag shouldBe true
            parsed.entitlementStartDate shouldBe null
            parsed.entitlementExpiryDate.toString() shouldBe "2002-06-24 (07D0)"
            parsed.formatRfu shouldBe null
            parsed.depositMethodOfPayment shouldBe ItsoPaymentMethod.Known.Cash
            parsed.depositVatSalesTax.hundredths shouldBe 2050
            parsed.shellDepositMethodOfPayment shouldBe ItsoPaymentMethod.Known.Cheque
            parsed.shellDepositVatSalesTax.hundredths shouldBe 0
            parsed.depositCurrency.type.name shouldBe "Global"
            parsed.depositCurrency.scale.multiplier shouldBe 10
            parsed.shellDepositCurrency.type.name shouldBe "Local"
            parsed.depositAmount shouldBe 1234
            parsed.shellDepositAmount shouldBe 99
            parsed.entitlementCode shouldBe 15
            parsed.concessionaryClass shouldBe 25
            parsed.secondaryHolderId shouldBe 0x11223344L
            parsed.forenameLength shouldBe 3
            parsed.forename shouldBe "Ada"
            parsed.surnameLength shouldBe 8
            parsed.surname shouldBe "Lovelace"
            parsed.halfDayOfWeek shouldBe 0x00FF
            parsed.validAtOrFrom shouldBe "0102030405060708090A0B0C0D0E0F1011"
            parsed.validTo shouldBe "0708090A0B0C0D0E0F1011121314151617"
            parsed.iin shouldBe "633597"
            parsed.paddingBytes shouldBe 0
        }
    }

    @Test
    fun `parses an ifr 2 ipe with no optional elements`() {
        // when
        val result = parseTyp16(typ16Ifr2NoOptional())

        // then
        assertSoftly {
            val parsed = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Success>().ipe
            parsed.formatRevision shouldBe 2
            parsed.ipeLengthBlocks shouldBe 8
            parsed.ipeBitMap.raw shouldBe 0
            parsed.secondaryHolderId shouldBe null
            parsed.forename shouldBe null
            parsed.surname shouldBe null
            parsed.halfDayOfWeek shouldBe null
            parsed.validAtOrFrom shouldBe null
            parsed.validTo shouldBe null
            parsed.iin shouldBe null
            parsed.paddingBytes shouldBe 3
            parsed.language?.isoCode shouldBe "en"
        }
    }

    @Test
    fun `parses an ifr 1 ipe with the iin and holder names`() {
        // when
        val result = parseTyp16(typ16Ifr1IinAndNames())

        // then
        assertSoftly {
            val parsed = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Success>().ipe
            parsed.formatRevision shouldBe 1
            parsed.ipeLengthBlocks shouldBe 39
            parsed.ipeBitMap.raw shouldBe 0x07
            parsed.entitlementStartDate.toString() shouldBe "1999-09-28 (03E8)"
            parsed.entitlementExpiryDate.toString() shouldBe "2002-06-24 (07D0)"
            parsed.formatRfu shouldBe 0
            parsed.dateOfBirth?.localDate shouldBe LocalDate.of(1980, 5, 17)
            parsed.language shouldBe null
            parsed.idFlags.gender shouldBe ItsoGender.Female
            parsed.idFlags.uri shouldBe true
            parsed.forenameLength shouldBe 2
            parsed.forename shouldBe "Bo"
            parsed.surnameLength shouldBe 1
            parsed.surname shouldBe "B"
            parsed.validAtOrFrom shouldBe null
            parsed.validTo shouldBe null
            parsed.iin shouldBe "633597"
            parsed.paddingBytes shouldBe 76
        }
    }

    @Test
    fun `treats language as absent when the uri flag is set`() {
        // expect
        val parsed = (parseTyp16(typ16Ifr1IinAndNames()) as ItsoIpeTyp16ParseResult.Success).ipe

        parsed.language shouldBe null
    }

    @ParameterizedTest
    @CsvSource(
        "0, NotKnown",
        "32, Female",
        "64, Male",
        "96, NotSpecified",
    )
    fun `decodes gender from the id flags`(
        rawFlags: Int,
        expected: ItsoGender,
    ) {
        // when
        val result = parseTyp16(typ16Ifr2NoOptional(idFlags = rawFlags))

        // then
        assertSoftly {
            val parsed = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Success>().ipe
            parsed.idFlags.gender shouldBe expected
        }
    }

    @Test
    fun `reports an unsupported format revision as a structured failure`() {
        // given
        val bytes = typ16Ifr1IinAndNames().toByteArray()
        bytes[1] = ((bytes[1].toInt() and 0xF0) or 0x03).toByte()

        // when
        val result = parseTyp16(ByteString(*bytes))

        // then
        assertSoftly {
            val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
            failure.reason shouldBe ItsoIpeParseFailureReason.UnsupportedFormatRevision
            failure.detail shouldBe "unsupported IPEFormatRevision 3"
        }
    }

    @Test
    fun `reports a too small declared length as a structured failure`() {
        // given
        val bytes = typ16Ifr1IinAndNames().toByteArray()
        bytes[0] = ((4 shl 2) or (bytes[0].toInt() and 0x03)).toByte()

        // when
        val result = parseTyp16(ByteString(*bytes))

        // then
        assertSoftly {
            val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
            failure.reason shouldBe ItsoIpeParseFailureReason.InvalidLength
        }
    }

    @Test
    fun `reports a payload shorter than the declared length as a structured failure`() {
        // given
        val payload = typ16Ifr1IinAndNames().toByteArray()
        val shortened = ByteArray(20)
        payload.copyInto(shortened, endIndex = 20)

        // when
        val result = parseTyp16(ByteString(*shortened))

        // then
        assertSoftly {
            val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
            failure.reason shouldBe ItsoIpeParseFailureReason.InvalidLength
        }
    }

    @Test
    fun `reports reserved bitmap bits as a structured failure`() {
        // given
        val bytes = typ16Ifr1IinAndNames().toByteArray()
        bytes[0] = (bytes[0].toInt() or 0x02).toByte()

        // when
        val result = parseTyp16(ByteString(*bytes))

        // then
        assertSoftly {
            val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
            failure.reason shouldBe ItsoIpeParseFailureReason.InvalidBitMap
        }
    }

    @Test
    fun `reports a name longer than the declared data as a structured failure`() {
        // given
        val bytes = typ16Ifr1IinAndNames().toByteArray()
        bytes[35] = 0x7F

        // when
        val result = parseTyp16(ByteString(*bytes))

        // then
        assertSoftly {
            val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
            failure.reason shouldBe ItsoIpeParseFailureReason.MalformedData
            failure.detail shouldBe "forename length 127 exceeds the IPE data"
        }
    }

    @Test
    fun `reports non-zero padding as a structured failure`() {
        // given
        val bytes = typ16Ifr1IinAndNames().toByteArray()
        bytes[149] = 0xFF.toByte()

        // when
        val result = parseTyp16(ByteString(*bytes))

        // then
        assertSoftly {
            val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
            failure.reason shouldBe ItsoIpeParseFailureReason.MalformedData
            failure.detail shouldBe "padding byte 149 is not zero"
        }
    }

    @Test
    fun `reports an invalid birth date as a structured failure`() {
        // when
        val result = parseTyp16(typ16Ifr2InvalidDateOfBirth())

        // then
        assertSoftly {
            val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
            failure.reason shouldBe ItsoIpeParseFailureReason.MalformedData
            failure.detail shouldBe "invalid DateOfBirth 198A0517"
        }
    }
}
