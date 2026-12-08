package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentAmount
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.Percentage
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoDateDecoder.decodeDate
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoDateDecoder.decodeDateTime
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

private fun parseTyp2(payload: ByteString) = listOf(payload).parseIpeTyp2(entryIndex = 1, entry = typ2IpeEntry())

private fun parseTyp2WithValueGroups(
    ipe: ByteString,
    valueGroups: List<ByteString>,
) = (listOf(ipe) + valueGroups).parseIpeTyp2(
    entryIndex = 1,
    entry = typ2IpeEntry(valueGroupPresent = true),
)

private fun parseTyp2ViaDispatch(payload: ByteString) = listOf(payload).parseIpeData(1, typ2IpeEntry())

class IpeTyp2ParserTest {
    @Nested
    inner class IpeDataGroup {
        @Test
        fun `parses a typ 2 ipe without an iin`() {
            // when
            val result = parseTyp2(typ2Payload())

            // then
            assertSoftly(result) {
                entryIndex shouldBe 1
                ipeHeader.length shouldBe 6
                ipeHeader.bitMap shouldBe 0
                ipeHeader.formatRevision shouldBe 1
                removeDate shouldBe TYP2_REMOVE_DATE
                productRetailer shouldBe TYP2_PRODUCT_RETAILER
                typ2Flags.raw shouldBe 0
                typ2Flags.printTicket shouldBe false
                typ2Flags.printReceipt shouldBe false
                threshold shouldBe TYP2_THRESHOLD
                topUpAmount shouldBe TYP2_TOP_UP_AMOUNT
                maxValue2 shouldBe TYP2_MAX_VALUE2
                maximumNegativeAmount shouldBe TYP2_MAXIMUM_NEGATIVE_AMOUNT
                deposit shouldBe
                    PaymentAmount(
                        amount = TYP2_DEPOSIT_AMOUNT.toLong(),
                        currency = Currency.fromNibble(TYP2_DEPOSIT_CURRENCY),
                        methodOfPayment = PaymentMethod.Known.Cash,
                        vatSalesTax = Percentage(TYP2_DEPOSIT_VAT),
                    )
                startDateAutoTopUp shouldBe TYP2_START_DATE_AUTO_TOP_UP.decodeDate()
                startDateAutoTopUp.toString() shouldBe "1999-09-28 (03E8)"
                iin.shouldBeNull()
                valueRecordDataGroups.shouldBeNull()
                valueRecords.shouldBeEmpty()
            }
        }

        @Test
        fun `parses a typ 2 ipe with an iin`() {
            // when
            val result = parseTyp2(typ2Payload(iin = "633597"))

            // then
            assertSoftly(result) {
                ipeHeader.length shouldBe 7
                ipeHeader.bitMap shouldBe 0x01
                iin shouldBe "633597"
                threshold shouldBe TYP2_THRESHOLD
                deposit.amount shouldBe TYP2_DEPOSIT_AMOUNT.toLong()
            }
        }

        @Test
        fun `decodes the print ticket and print receipt flags`() {
            // when
            val result = parseTyp2(typ2Payload(flags = 0x60))

            // then
            assertSoftly(result.typ2Flags) {
                raw shouldBe 0x60
                printTicket shouldBe true
                printReceipt shouldBe true
            }
        }

        @Test
        fun `keeps rfu flag bits in the raw value without decoding them`() {
            // when
            val result = parseTyp2(typ2Payload(flags = 0x9F))

            // then
            assertSoftly(result.typ2Flags) {
                raw shouldBe 0x9F
                printTicket shouldBe false
                printReceipt shouldBe false
            }
        }

        @Test
        fun `accepts an ipe length longer than the data`() {
            // when
            val result = parseTyp2(typ2Payload(ipeLength = 7))

            // then
            result.ipeHeader.byteLength shouldBe 28
            result.iin.shouldBeNull()
        }
    }

    @Nested
    inner class ValueRecordParsing {
        @Test
        fun `parses a typ 2 value record`() {
            // when
            val result = typ2ValueRecord().parseIpeTyp2ValueRecord()

            // then
            result.shouldBeTypeOf<IpeTyp2ValueRecord>()
            assertSoftly(result) {
                transactionType shouldBe 0x1
                transactionSequenceNumber shouldBe 0x222
                dateTimeStamp shouldBe 0x333333.decodeDateTime()
                isamIdModifier shouldBe "44444444".hexToByteString()
                actionSequenceNumber shouldBe 0x55
                value shouldBe 1234
                valueCurrency shouldBe Currency.fromNibble(0x05)
                countJourneyLegs shouldBe 3
                cumulativeFare shouldBe 0x1ABC
                typ2ValueFlags.raw shouldBe 0x05
                typ2ValueFlags.autoTopUp shouldBe true
                typ2ValueFlags.ipePriorityOverride shouldBe false
                typ2ValueFlags.autoTopUpInternal shouldBe true
            }
        }

        @Test
        fun `decodes a negative value as two's complement`() {
            // when
            val result = typ2ValueRecord(value = 0xFF38).parseIpeTyp2ValueRecord()

            // then
            result.shouldBeTypeOf<IpeTyp2ValueRecord>()
            result.value shouldBe -200
        }

        @Test
        fun `decodes the extremes of the signed value range`() {
            // expect
            (typ2ValueRecord(value = 0x7FFF).parseIpeTyp2ValueRecord() as IpeTyp2ValueRecord).value shouldBe 32767
            (typ2ValueRecord(value = 0x8000).parseIpeTyp2ValueRecord() as IpeTyp2ValueRecord).value shouldBe -32768
        }

        @Test
        fun `decodes the maximum cumulative fare and every value flag`() {
            // when
            val result =
                typ2ValueRecord(cumulativeFare = 0x1FFF, typ2ValueFlags = 0x07, countJourneyLegs = 0xF)
                    .parseIpeTyp2ValueRecord()

            // then
            result.shouldBeTypeOf<IpeTyp2ValueRecord>()
            assertSoftly(result) {
                cumulativeFare shouldBe 0x1FFF
                countJourneyLegs shouldBe 0xF
                typ2ValueFlags.autoTopUp shouldBe true
                typ2ValueFlags.ipePriorityOverride shouldBe true
                typ2ValueFlags.autoTopUpInternal shouldBe true
            }
        }

        @Test
        fun `decodes cleared value flags`() {
            // when
            val result = typ2ValueRecord(typ2ValueFlags = 0x02).parseIpeTyp2ValueRecord()

            // then
            result.shouldBeTypeOf<IpeTyp2ValueRecord>()
            assertSoftly(result.typ2ValueFlags) {
                raw shouldBe 0x02
                autoTopUp shouldBe false
                ipePriorityOverride shouldBe true
                autoTopUpInternal shouldBe false
            }
        }
    }

    @Nested
    inner class ValueRecordDataGroupParsing {
        @ParameterizedTest(name = "{0} value records")
        @ValueSource(ints = [0, 1, 2, 3, 4, 5])
        fun `parses every vg bit map record count`(count: Int) {
            // given
            val records = (1..count).map { typ2ValueRecord(transactionSequenceNumber = it, value = it * 100) }
            val group = typ2ValueRecordDataGroup(records)

            // when
            val result = parseTyp2WithValueGroups(typ2Payload(), listOf(group))

            // then
            val parsed =
                result.valueRecordDataGroups
                    .shouldNotBeNull()
                    .single()
                    .shouldBeTypeOf<ValueRecordDataGroup.Parsed>()
            parsed.header.formatRevision shouldBe 9
            parsed.valueRecords shouldHaveSize count
            parsed.valueRecords.map { (it as IpeTyp2ValueRecord).value } shouldBe (1..count).map { it * 100 }
        }

        @Test
        fun `orders value records across both value group copies newest first`() {
            // given
            val current =
                typ2ValueRecordDataGroup(
                    listOf(
                        typ2ValueRecord(transactionSequenceNumber = 4, value = 400),
                        typ2ValueRecord(transactionSequenceNumber = 2, value = 200),
                    ),
                )
            val previous =
                typ2ValueRecordDataGroup(
                    listOf(
                        typ2ValueRecord(transactionSequenceNumber = 3, value = 300),
                        typ2ValueRecord(transactionSequenceNumber = 1, value = 100),
                    ),
                )

            // when
            val result = parseTyp2WithValueGroups(typ2Payload(), listOf(current, previous))

            // then
            result.valueRecords.map { it.value } shouldBe listOf(400, 300, 200, 100)
        }

        @Test
        fun `keeps the ipe when a value group is truncated`() {
            // given
            val group = typ2ValueRecordDataGroup(listOf(typ2ValueRecord())).substring(0, 10)

            // when
            val result = parseTyp2WithValueGroups(typ2Payload(), listOf(group))

            // then
            val unparsed =
                result.valueRecordDataGroups
                    .shouldNotBeNull()
                    .single()
                    .shouldBeTypeOf<ValueRecordDataGroup.Unparsed>()
            unparsed.reason shouldBe ValueRecordParseFailureReason.MalformedData
            unparsed.payload shouldBe group
            result.valueRecords.shouldBeEmpty()
        }

        @Test
        fun `keeps the ipe when a value group has an unsupported format revision`() {
            // given
            val group = typ2ValueRecordDataGroup(listOf(typ2ValueRecord()), vgFormatRevision = 10)

            // when
            val result = parseTyp2WithValueGroups(typ2Payload(), listOf(group))

            // then
            result.valueRecordDataGroups
                .shouldNotBeNull()
                .single()
                .shouldBeTypeOf<ValueRecordDataGroup.Unparsed>()
                .reason shouldBe ValueRecordParseFailureReason.MalformedData
        }

        @Test
        fun `dispatches typ 2 value records from the shared value record parser`() {
            // when
            val result = typ2ValueRecord().parseValueRecord(typ2IpeEntry())

            // then
            result.shouldBeTypeOf<IpeTyp2ValueRecord>()
        }
    }

    @Nested
    inner class MalformedData {
        @ParameterizedTest(name = "IPEBitMap {0}")
        @ValueSource(ints = [0x02, 0x04, 0x08, 0x10, 0x20, 0x3F])
        fun `reports rfu ipe bit map bits`(bitMap: Int) {
            // expect
            val result =
                shouldThrow<IllegalArgumentException> {
                    parseTyp2(typ2Payload(bitMap = bitMap))
                }
            result.message shouldBe "unsupported IPEBitMap ${bitMap.toString(16).uppercase()}"
        }

        @ParameterizedTest(name = "IPEFormatRevision {0}")
        @ValueSource(ints = [0, 2, 3, 15])
        fun `reports an unsupported format revision`(formatRevision: Int) {
            // expect
            val result =
                shouldThrow<IllegalArgumentException> {
                    parseTyp2(typ2Payload(formatRevision = formatRevision))
                }
            result.message shouldBe "unsupported IPEFormatRevision $formatRevision"
        }

        @Test
        fun `reports an ipe length too short for the mandatory data`() {
            // expect
            val result =
                shouldThrow<IllegalArgumentException> {
                    parseTyp2(typ2Payload(ipeLength = 5))
                }
            result.message shouldBe "IPELength 5 is too short for TYP 2 data of 22 bytes"
        }

        @Test
        fun `reports an ipe length too short for the iin`() {
            // expect
            val result =
                shouldThrow<IllegalArgumentException> {
                    parseTyp2(typ2Payload(iin = "633597", ipeLength = 6))
                }
            result.message shouldBe "IPELength 6 is too short for TYP 2 data of 25 bytes"
        }

        @Test
        fun `returns unparsed data when the format revision is unsupported`() {
            // given
            val payload = typ2Payload(formatRevision = 2)

            // when
            val result = parseTyp2ViaDispatch(payload)

            // then
            val unparsed = result.shouldBeTypeOf<IpeData.UnparsedIpeData>()
            unparsed.reason shouldBe IpeParseFailureReason.MalformedData
            unparsed.payload shouldBe payload
        }

        @Test
        fun `returns unparsed data when the bit map has rfu bits set`() {
            // given
            val payload = typ2Payload(bitMap = 0x02)

            // when
            val result = parseTyp2ViaDispatch(payload)

            // then
            result.shouldBeTypeOf<IpeData.UnparsedIpeData>().reason shouldBe IpeParseFailureReason.MalformedData
        }

        @Test
        fun `returns unparsed data when the ipe length is too short`() {
            // when
            val result = parseTyp2ViaDispatch(typ2Payload(ipeLength = 2))

            // then
            result.shouldBeTypeOf<IpeData.UnparsedIpeData>().reason shouldBe IpeParseFailureReason.MalformedData
        }

        @Test
        fun `returns unparsed data when the ipe length runs past the data`() {
            // given
            val payload = typ2Payload(ipeLength = 63).substring(0, 24)

            // when
            val result = parseTyp2ViaDispatch(payload)

            // then
            val unparsed = result.shouldBeTypeOf<IpeData.UnparsedIpeData>()
            unparsed.reason shouldBe IpeParseFailureReason.MalformedData
            unparsed.payload shouldBe payload
        }

        @Test
        fun `returns unparsed data when the padding is not zero`() {
            // when
            val result = parseTyp2ViaDispatch(typ2Payload(paddingByte = 0x01))

            // then
            result.shouldBeTypeOf<IpeData.UnparsedIpeData>().reason shouldBe IpeParseFailureReason.MalformedData
        }

        @Test
        fun `returns unparsed data when the ipe is truncated`() {
            // given
            val payload = typ2Payload().substring(0, 10)

            // when
            val result = parseTyp2ViaDispatch(payload)

            // then
            val unparsed = result.shouldBeTypeOf<IpeData.UnparsedIpeData>()
            unparsed.reason shouldBe IpeParseFailureReason.MalformedData
            unparsed.payload shouldBe payload
        }

        @Test
        fun `dispatches a valid typ 2 ipe to the typed parser`() {
            // when
            val result = parseTyp2ViaDispatch(typ2Payload())

            // then
            result.shouldBeTypeOf<IpeTyp2>().productRetailer shouldBe TYP2_PRODUCT_RETAILER
        }
    }
}
