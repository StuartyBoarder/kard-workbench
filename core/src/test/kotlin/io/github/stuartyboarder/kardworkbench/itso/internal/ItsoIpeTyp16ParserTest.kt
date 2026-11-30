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
import io.github.stuartyboarder.kardworkbench.itso.api.ipeBuilder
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

        // when
        val result =
            ipeBuilder(3, entry) {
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
            }.build()

        // then
        assertSoftly(result) {
            entryIndex shouldBe 3
            this.entry shouldBe entry
            formatRevision shouldBe 2
            entitlementExpiryDate shouldBe expiry
            forename shouldBe "Ada"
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
        val parsed = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Success>().ipe
        assertSoftly(parsed) {
            entryIndex shouldBe TYP16_ENTRY_INDEX
            entry.type shouldBe 16
            formatRevision shouldBe 2
            ipeLengthBlocks shouldBe 38
            ipeBitMap.raw shouldBe 0x1F
            ipeBitMap.iinPresent shouldBe true
            ipeBitMap.secondaryHolderIdPresent shouldBe true
            ipeBitMap.holderNamePresent shouldBe true
            ipeBitMap.validityAreaPresent shouldBe true
            ipeBitMap.validToPresent shouldBe true
            removeDate shouldBe 255
            cpicc shouldBe 0x1234
            idFlags.personalised shouldBe true
            idFlags.gender shouldBe ItsoGender.Male
            idFlags.uri shouldBe false
            idFlags.companionAllowed shouldBe true
            idFlags.printTicket shouldBe false
            idFlags.depositRefundable shouldBe true
            idFlags.shellDepositRefundable shouldBe false
            roundingFlagsEnable shouldBe true
            roundingFlagsRfu shouldBe false
            passbackTimeMinutes shouldBe 15
            dateOfBirth?.localDate shouldBe LocalDate.of(1980, 5, 17)
            dateOfBirth?.toString() shouldBe "1980-05-17"
            language?.isoCode shouldBe "en"
            language?.code shouldBe 44
            holderId shouldBe 0x01020304L
            roundingFlag shouldBe true
            roundingValueFlag shouldBe true
            entitlementStartDate shouldBe null
            entitlementExpiryDate.toString() shouldBe "2002-06-24 (07D0)"
            formatRfu shouldBe null
            depositMethodOfPayment shouldBe ItsoPaymentMethod.Known.Cash
            depositVatSalesTax.hundredths shouldBe 2050
            shellDepositMethodOfPayment shouldBe ItsoPaymentMethod.Known.Cheque
            shellDepositVatSalesTax.hundredths shouldBe 0
            depositCurrency.type.name shouldBe "Global"
            depositCurrency.scale.multiplier shouldBe 10
            shellDepositCurrency.type.name shouldBe "Local"
            depositAmount shouldBe 1234
            shellDepositAmount shouldBe 99
            entitlementCode shouldBe 15
            concessionaryClass shouldBe 25
            secondaryHolderId shouldBe 0x11223344L
            forenameLength shouldBe 3
            forename shouldBe "Ada"
            surnameLength shouldBe 8
            surname shouldBe "Lovelace"
            halfDayOfWeek shouldBe 0x00FF
            validAtOrFrom shouldBe "0102030405060708090A0B0C0D0E0F1011"
            validTo shouldBe "0708090A0B0C0D0E0F1011121314151617"
            iin shouldBe "633597"
            paddingBytes shouldBe 0
        }
    }

    @Test
    fun `parses an ifr 2 ipe with no optional elements`() {
        // when
        val result = parseTyp16(typ16Ifr2NoOptional())

        // then
        val parsed = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Success>().ipe
        assertSoftly(parsed) {
            formatRevision shouldBe 2
            ipeLengthBlocks shouldBe 8
            ipeBitMap.raw shouldBe 0
            secondaryHolderId shouldBe null
            forename shouldBe null
            surname shouldBe null
            halfDayOfWeek shouldBe null
            validAtOrFrom shouldBe null
            validTo shouldBe null
            iin shouldBe null
            paddingBytes shouldBe 3
            language?.isoCode shouldBe "en"
        }
    }

    @Test
    fun `parses an ifr 1 ipe with the iin and holder names`() {
        // when
        val result = parseTyp16(typ16Ifr1IinAndNames())

        // then
        val parsed = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Success>().ipe
        assertSoftly(parsed) {
            formatRevision shouldBe 1
            ipeLengthBlocks shouldBe 39
            ipeBitMap.raw shouldBe 0x07
            entitlementStartDate.toString() shouldBe "1999-09-28 (03E8)"
            entitlementExpiryDate.toString() shouldBe "2002-06-24 (07D0)"
            formatRfu shouldBe 0
            dateOfBirth?.localDate shouldBe LocalDate.of(1980, 5, 17)
            language shouldBe null
            idFlags.gender shouldBe ItsoGender.Female
            idFlags.uri shouldBe true
            forenameLength shouldBe 2
            forename shouldBe "Bo"
            surnameLength shouldBe 1
            surname shouldBe "B"
            validAtOrFrom shouldBe null
            validTo shouldBe null
            iin shouldBe "633597"
            paddingBytes shouldBe 76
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
        val parsed = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Success>().ipe
        assertSoftly(parsed) {
            idFlags.gender shouldBe expected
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
        val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
        assertSoftly(failure) {
            reason shouldBe ItsoIpeParseFailureReason.UnsupportedFormatRevision
            detail shouldBe "unsupported IPEFormatRevision 3"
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
        val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
        assertSoftly(failure) {
            reason shouldBe ItsoIpeParseFailureReason.InvalidLength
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
        val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
        assertSoftly(failure) {
            reason shouldBe ItsoIpeParseFailureReason.InvalidLength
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
        val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
        assertSoftly(failure) {
            reason shouldBe ItsoIpeParseFailureReason.InvalidBitMap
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
        val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
        assertSoftly(failure) {
            reason shouldBe ItsoIpeParseFailureReason.MalformedData
            detail shouldBe "forename length 127 exceeds the IPE data"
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
        val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
        assertSoftly(failure) {
            reason shouldBe ItsoIpeParseFailureReason.MalformedData
            detail shouldBe "padding byte 149 is not zero"
        }
    }

    @Test
    fun `reports an invalid birth date as a structured failure`() {
        // when
        val result = parseTyp16(typ16Ifr2InvalidDateOfBirth())

        // then
        val failure = result.shouldBeTypeOf<ItsoIpeTyp16ParseResult.Failure>()
        assertSoftly(failure) {
            reason shouldBe ItsoIpeParseFailureReason.MalformedData
            detail shouldBe "invalid DateOfBirth 198A0517"
        }
    }
}
