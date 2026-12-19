package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.Gender
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp14
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Payload
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Type
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentAmount
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.Percentage
import io.github.stuartyboarder.kardworkbench.itso.internal.DateDecoder.decodeDate
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

private fun parseTyp14(payload: ByteString) =
    payload.parseIpeTyp14(entryIndex = TYP14_ENTRY_INDEX, entry = typ14IpeEntry())

private fun parseTyp14ViaDispatch(payload: ByteString) =
    listOf(payload).parseIpeData(TYP14_ENTRY_INDEX, typ14IpeEntry())

class IpeTyp14ParserTest {
    @Nested
    inner class IpeFormatRevision2 {
        @Test
        fun `parses an ifr 2 ipe with every optional element present`() {
            // when
            val result = parseTyp14(typ14Ifr2AllOptional())

            // then
            result.shouldBeTypeOf<IpeTyp14>()
            assertSoftly(result) {
                entryIndex shouldBe TYP14_ENTRY_INDEX
                entry.typ shouldBe 14
                ipeHeader.formatRevision shouldBe 2
                ipeHeader.length shouldBe 11
                ipeHeader.bitMap shouldBe 0x0F
                removeDate shouldBe TYP14_REMOVE_DATE
                cpicc shouldBe TYP14_CPICC
                idFlags.personalised shouldBe true
                idFlags.gender shouldBe Gender.Male
                idFlags.uri shouldBe false
                idFlags.companionAllowed shouldBe true
                idFlags.printTicket shouldBe false
                idFlags.depositRefundable shouldBe true
                idFlags.shellDepositRefundable shouldBe false
                roundingFlagsEnable shouldBe true
                passbackTimeMinutes shouldBe TYP14_PASSBACK_TIME
                holderId shouldBe TYP14_HOLDER_ID
                roundingFlag shouldBe true
                roundingValueFlag shouldBe true
                entitlementStartDate shouldBe TYP14_ENTITLEMENT_START_DATE.decodeDate()
                entitlementStartDate.toString() shouldBe "1999-09-28 (03E8)"
                entitlementExpiryDate shouldBe TYP14_ENTITLEMENT_EXPIRY_DATE.decodeDate()
                entitlementExpiryDate.toString() shouldBe "2002-06-24 (07D0)"
                deposit shouldBe
                    PaymentAmount(
                        amount = TYP14_DEPOSIT_AMOUNT.toLong(),
                        currency = Currency.fromNibble(TYP14_DEPOSIT_CURRENCY),
                        methodOfPayment = PaymentMethod.Known.Cash,
                        vatSalesTax = Percentage(TYP14_DEPOSIT_VAT),
                    )
                entitlementCode shouldBe TYP14_ENTITLEMENT_CODE
                concessionaryClass shouldBe TYP14_CONCESSIONARY_CLASS
                secondaryHolderId shouldBe 0x11223344L
                halfDayOfWeek shouldBe 0x00FF
                validAtOrFrom shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                validTo shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                iin shouldBe "633597"
            }
        }

        @Test
        fun `parses an ifr 2 ipe with no optional elements`() {
            // when
            val result = parseTyp14(typ14Ifr2NoOptional())

            // then
            result.shouldBeTypeOf<IpeTyp14>()
            assertSoftly(result) {
                ipeHeader.formatRevision shouldBe 2
                ipeHeader.length shouldBe 6
                ipeHeader.bitMap shouldBe 0
                entitlementStartDate shouldBe TYP14_ENTITLEMENT_START_DATE.decodeDate()
                entitlementExpiryDate shouldBe TYP14_ENTITLEMENT_EXPIRY_DATE.decodeDate()
                secondaryHolderId.shouldBeNull()
                halfDayOfWeek.shouldBeNull()
                validAtOrFrom.shouldBeNull()
                validTo.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `reads optional elements independently when the validity area is absent`() {
            // when
            val result = parseTyp14(typ14Ifr2SecondaryHolderAndValidTo())

            // then
            result.shouldBeTypeOf<IpeTyp14>()
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0x0A
                secondaryHolderId shouldBe 0x11223344L
                halfDayOfWeek.shouldBeNull()
                validAtOrFrom.shouldBeNull()
                validTo shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses an ifr 2 ipe with only an iin`() {
            // when
            val result = parseTyp14(typ14Ifr2IinOnly())

            // then
            result.shouldBeTypeOf<IpeTyp14>()
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0x01
                iin shouldBe "633597"
                secondaryHolderId.shouldBeNull()
                validAtOrFrom.shouldBeNull()
                validTo.shouldBeNull()
            }
        }
    }

    @Nested
    inner class IpeFormatRevision1 {
        @Test
        fun `parses an ifr 1 ipe with every optional element present`() {
            // when
            val result = parseTyp14(typ14Ifr1AllOptional())

            // then
            result.shouldBeTypeOf<IpeTyp14>()
            assertSoftly(result) {
                ipeHeader.formatRevision shouldBe 1
                ipeHeader.length shouldBe 11
                ipeHeader.bitMap shouldBe 0x0F
                entitlementStartDate.shouldBeNull()
                entitlementExpiryDate shouldBe TYP14_ENTITLEMENT_EXPIRY_DATE.decodeDate()
                entitlementExpiryDate.toString() shouldBe "2002-06-24 (07D0)"
                secondaryHolderId shouldBe 0x11223344L
                halfDayOfWeek shouldBe 0x00FF
                validAtOrFrom shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                validTo shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                iin shouldBe "633597"
            }
        }

        @Test
        fun `parses an ifr 1 ipe with no optional elements`() {
            // when
            val result = parseTyp14(typ14Ifr1NoOptional())

            // then
            result.shouldBeTypeOf<IpeTyp14>()
            assertSoftly(result) {
                ipeHeader.formatRevision shouldBe 1
                ipeHeader.bitMap shouldBe 0
                entitlementStartDate.shouldBeNull()
                entitlementExpiryDate shouldBe TYP14_ENTITLEMENT_EXPIRY_DATE.decodeDate()
                secondaryHolderId.shouldBeNull()
                halfDayOfWeek.shouldBeNull()
                validAtOrFrom.shouldBeNull()
                validTo.shouldBeNull()
                iin.shouldBeNull()
            }
        }
    }

    @Nested
    inner class Flags {
        @Test
        fun `decodes cleared rounding flags`() {
            // when
            val result =
                parseTyp14(
                    typ14WithRoundingFlags(
                        roundingFlagsEnable = false,
                        roundingFlag = false,
                        roundingValueFlag = false,
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp14>()
            assertSoftly(result) {
                roundingFlagsEnable shouldBe false
                roundingFlag shouldBe false
                roundingValueFlag shouldBe false
            }
        }

        @Test
        fun `decodes rounding flags independently of the enable flag`() {
            // when
            val result =
                parseTyp14(
                    typ14WithRoundingFlags(
                        roundingFlagsEnable = true,
                        roundingFlag = true,
                        roundingValueFlag = false,
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp14>()
            assertSoftly(result) {
                roundingFlagsEnable shouldBe true
                roundingFlag shouldBe true
                roundingValueFlag shouldBe false
            }
        }
    }

    @Nested
    inner class MalformedData {
        @ParameterizedTest(name = "IPEFormatRevision {0}")
        @ValueSource(ints = [0, 3, 15])
        fun `reports an unsupported format revision`(formatRevision: Int) {
            // expect
            val result =
                shouldThrow<IllegalArgumentException> {
                    parseTyp14(typ14WithRevision(formatRevision))
                }
            result.message shouldBe "unsupported IPEFormatRevision $formatRevision"
        }

        @Test
        fun `returns unparsed data when the format revision is unsupported`() {
            // given
            val payload = typ14WithRevision(3)

            // when
            val result = parseTyp14ViaDispatch(payload)

            // then
            val unparsed = result.shouldBeTypeOf<IpeData.UnparsedIpeData>()
            unparsed.reason shouldBe IpeParseFailureReason.MalformedData
            unparsed.payload shouldBe payload
        }

        @Test
        fun `returns unparsed data when the bit map sets a reserved bit`() {
            // given
            val payload = typ14WithBitMap(0x10)

            // when
            val result = parseTyp14ViaDispatch(payload)

            // then
            val unparsed = result.shouldBeTypeOf<IpeData.UnparsedIpeData>()
            unparsed.reason shouldBe IpeParseFailureReason.MalformedData
            unparsed.payload shouldBe payload
        }

        @Test
        fun `returns unparsed data when the ipe length is shorter than its data elements`() {
            // when
            val result = parseTyp14ViaDispatch(typ14WithIpeLength(2))

            // then
            result.shouldBeTypeOf<IpeData.UnparsedIpeData>().reason shouldBe
                IpeParseFailureReason.MalformedData
        }

        @Test
        fun `returns unparsed data when the ipe is truncated`() {
            // given
            val payload = typ14Ifr2AllOptional().substring(0, 10)

            // when
            val result = parseTyp14ViaDispatch(payload)

            // then
            val unparsed = result.shouldBeTypeOf<IpeData.UnparsedIpeData>()
            unparsed.reason shouldBe IpeParseFailureReason.MalformedData
            unparsed.payload shouldBe payload
        }

        @Test
        fun `returns unparsed data when the padding is not zero`() {
            // given
            val bytes = typ14Ifr2NoOptional().toByteArray()
            bytes[22] = 0x01
            val payload = ByteString(*bytes)

            // when
            val result = parseTyp14ViaDispatch(payload)

            // then
            val unparsed = result.shouldBeTypeOf<IpeData.UnparsedIpeData>()
            unparsed.reason shouldBe IpeParseFailureReason.MalformedData
            unparsed.payload shouldBe payload
        }

        @Test
        fun `dispatches a valid typ 14 ipe to the typed parser`() {
            // when
            val result = parseTyp14ViaDispatch(typ14Ifr2AllOptional())

            // then
            val parsed = result.shouldBeTypeOf<IpeTyp14>()
            parsed.entry.typ shouldBe 14
            parsed.entitlementExpiryDate shouldBe TYP14_ENTITLEMENT_EXPIRY_DATE.decodeDate()
        }
    }
}
