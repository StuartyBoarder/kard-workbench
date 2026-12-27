package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Payload
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Type
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentAmount
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.Percentage
import io.github.stuartyboarder.kardworkbench.itso.api.TransactionType
import io.github.stuartyboarder.kardworkbench.itso.api.ValueGroupExtension
import io.github.stuartyboarder.kardworkbench.itso.api.ValueGroupExtensionParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.internal.DateDecoder.decodeDateTime
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.datetime.LocalDateTime
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

private fun parseTyp23(payload: ByteString) =
    listOf(payload).parseIpeTyp23(entryIndex = 1, entry = ipeDirEntry(typ = 23))

private fun parseTyp23WithValueGroups(
    ipe: ByteString,
    valueGroups: List<ByteString>,
) = (listOf(ipe) + valueGroups).parseIpeTyp23(
    entryIndex = 1,
    entry = ipeDirEntry(typ = 23, valueGroupPresent = true),
)

private fun valueRecordDataGroup(
    ifr: Int,
    records: List<ByteString>,
    vgFormatRevision: Int = ifr + 8,
): ByteString {
    require(records.size in 0..5) { "VGBitMap supports 0 to 5 value records" }
    val datasetBytes = 2 + records.size * 15
    val paddedBytes = (datasetBytes + 3) / 4 * 4
    val vgLength = paddedBytes / 4
    val presence = ((1 shl records.size) - 1) shl (6 - records.size)
    return ByteString(
        IpeBuilder(paddedBytes)
            .apply {
                appendBits(vgLength, 6) // VGLength
                appendBits(presence, 6) // VGBitMap
                appendBits(vgFormatRevision, 4) // VGFormatRevision
                records.forEach { record ->
                    record.toByteArray().forEach { appendByte(it.toInt() and 0xFF) }
                }
            }.bytes,
    )
}

private fun typ23ValueRecord(
    transactionType: Int = 0x1,
    transactionSequenceNumber: Int = 0x222,
    dateTimeStamp: Int = 0x333333,
    isamIdModifier: Int = 0x44444444,
    actionSequenceNumber: Int = 0x55,
    countRemainingRidesJourneys: Int = 0x66,
    countTransfers: Int = 0x77,
    typ23ValueFlags: Int = 0x88,
) = ByteString(
    IpeBuilder(15)
        .apply {
            appendBits(transactionType, 4)
            appendBits(transactionSequenceNumber, 12)
            appendBits(dateTimeStamp, 24)
            appendWord(isamIdModifier.toLong())
            appendByte(actionSequenceNumber)
            appendByte(countRemainingRidesJourneys)
            appendByte(countTransfers)
            appendByte(typ23ValueFlags)
            // Offsets 13-14 are RFU and remain zero.
        }.bytes,
)

private fun assertMandatoryFields(
    result: IpeTyp23,
    ifr: Int,
    ipeLengthBlocks: Int,
) {
    assertSoftly(result) {
        ipeHeader.formatRevision shouldBe ifr
        ipeHeader.length shouldBe ipeLengthBlocks
        removeDate shouldBe 0x13
        productRetailer shouldBe 0x1234
        typ23Flags shouldBe 0x02
        passbackTimeMinutes shouldBe 15
        issueDate.toString() shouldBe "1999-09-28 (03E8)"
        validityCode shouldBe 7
        expiryTime shouldBe 900
        classCode shouldBe 5
        partySizeAdult shouldBe 1
        partySizeChild shouldBe 2
        partySizeConcession shouldBe 3
        amountPaid shouldBe
            PaymentAmount(
                amount = if (ifr == 1) 0x1234L else 0x01020304L,
                currency = Currency.fromNibble(0x05),
                methodOfPayment = PaymentMethod.Known.Cash,
                vatSalesTax = Percentage(0x123),
            )
        photocardNumber shouldBe 0x0A0B0C0DL
        promotionCode shouldBe 0x22
        cpicc shouldBe 0xBEEF
        autoRenewQuantity shouldBe if (ifr == 3) 6 else null
        validityStartDts shouldBe
            if (ifr == 3) {
                ItsoDateTime.Valid(LocalDateTime(2028, 11, 24, 20, 17), rawBits = 1)
            } else {
                null
            }
    }
}

class IpeTyp23ParserTest {
    @Nested
    inner class IpeTyp23FormatRevision1 {
        @Test
        fun `parses a typ 23 ifr 1 with no optional fields`() {
            // when
            val result = parseTyp23(typ23Payload(1, OptionalElements()))

            // then
            result.shouldBeTypeOf<IpeTyp23>()
            assertMandatoryFields(result, ifr = 1, ipeLengthBlocks = 7)
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0
                origin1.shouldBeNull()
                destination1.shouldBeNull()
                routeCode.shouldBeNull()
                typ23Mode.shouldBeNull()
                maxTransfers.shouldBeNull()
                timeLimit.shouldBeNull()
                valueOfRideJourney.shouldBeNull()
                valueOfRideJourneyCurrencyCode.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 23 ifr 1 with all optional fields`() {
            // when
            val result =
                parseTyp23(
                    typ23Payload(
                        1,
                        OptionalElements(
                            OptionalGroup,
                            "CB0430303030",
                            "CB0431313131",
                            iin = "633597",
                        ),
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp23>()
            assertMandatoryFields(result, ifr = 1, ipeLengthBlocks = 12)
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0x0F
                typ23Mode shouldBe 3
                maxTransfers shouldBe 4
                timeLimit shouldBe 60
                valueOfRideJourney shouldBe 0x0BB8L
                valueOfRideJourneyCurrencyCode shouldBe Currency.fromNibble(0x0A)
                origin1 shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                destination1 shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                routeCode.shouldBeNull()
                iin shouldBe "633597"
            }
        }
    }

    @Nested
    inner class IpeTyp23FormatRevision2 {
        @Test
        fun `parses a typ 23 ifr 2 with no optional fields`() {
            // when
            val result = parseTyp23(typ23Payload(2, OptionalElements()))

            // then
            result.shouldBeTypeOf<IpeTyp23>()
            assertMandatoryFields(result, ifr = 2, ipeLengthBlocks = 8)
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0
                origin1.shouldBeNull()
                destination1.shouldBeNull()
                routeCode.shouldBeNull()
                typ23Mode.shouldBeNull()
                maxTransfers.shouldBeNull()
                timeLimit.shouldBeNull()
                valueOfRideJourney.shouldBeNull()
                valueOfRideJourneyCurrencyCode.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 23 ifr 2 with all optional fields`() {
            // when
            val result =
                parseTyp23(
                    typ23Payload(
                        2,
                        OptionalElements(
                            OptionalGroup,
                            "CB0430303030",
                            "CB0431313131",
                            "0102030405",
                            "633597",
                        ),
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp23>()
            assertMandatoryFields(result, ifr = 2, ipeLengthBlocks = 14)
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0x0B
                typ23Mode shouldBe 3
                maxTransfers shouldBe 4
                timeLimit shouldBe 60
                valueOfRideJourney shouldBe 0x0BB8L
                valueOfRideJourneyCurrencyCode shouldBe Currency.fromNibble(0x0A)
                routeCode shouldBe ByteString(1, 2, 3, 4, 5)
                origin1 shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                destination1 shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                iin shouldBe "633597"
            }
        }
    }

    @Nested
    inner class IpeTyp23FormatRevision3 {
        @Test
        fun `parses a typ 23 ifr 3 with no optional fields`() {
            // when
            val result = parseTyp23(typ23Payload(3, OptionalElements()))

            // then
            result.shouldBeTypeOf<IpeTyp23>()
            assertMandatoryFields(result, ifr = 3, ipeLengthBlocks = 9)
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0
                origin1.shouldBeNull()
                destination1.shouldBeNull()
                routeCode.shouldBeNull()
                typ23Mode.shouldBeNull()
                maxTransfers.shouldBeNull()
                timeLimit.shouldBeNull()
                valueOfRideJourney.shouldBeNull()
                valueOfRideJourneyCurrencyCode.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 23 ifr 3 with all optional fields`() {
            // when
            val result =
                parseTyp23(
                    typ23Payload(
                        3,
                        OptionalElements(
                            OptionalGroup,
                            "CB0430303030",
                            "CB0431313131",
                            "0102030405",
                            "633597",
                        ),
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp23>()
            assertMandatoryFields(result, ifr = 3, ipeLengthBlocks = 16)
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0x0B
                typ23Mode shouldBe 3
                maxTransfers shouldBe 4
                timeLimit shouldBe 60
                valueOfRideJourney shouldBe 0x01020304L
                valueOfRideJourneyCurrencyCode shouldBe Currency.fromNibble(0x0A)
                routeCode shouldBe ByteString(1, 2, 3, 4, 5)
                origin1 shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                destination1 shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                iin shouldBe "633597"
            }
        }
    }

    @Nested
    inner class IpeTyp23ValueRecordParsing {
        @Test
        fun `parses a typ23 value record`() {
            // given
            val valueRecord = typ23ValueRecord()

            // when
            val result = valueRecord.parseIpeTyp23ValueRecord()

            // then
            result.shouldBeTypeOf<IpeTyp23ValueRecord>()
            assertSoftly(result) {
                transactionType shouldBe TransactionType.Sale
                transactionSequenceNumber shouldBe 0x222
                dateTimeStamp shouldBe 0x333333.decodeDateTime()
                isamIdModifier shouldBe "44444444".hexToByteString()
                actionSequenceNumber shouldBe 0x55
                countRemainingRidesJourneys shouldBe 0x66
                countTransfers shouldBe 0x77
                typ23ValueFlags shouldBe 0x88
            }
        }
    }

    @Nested
    inner class IpeTyp23ValueRecordFields {
        @Test
        fun `requires a full 15 byte value record`() {
            // expect
            shouldThrow<IllegalArgumentException> {
                typ23ValueRecord().substring(0, 13).parseIpeTyp23ValueRecord()
            }
        }

        @Test
        fun `decodes the auto renew flag from bit 0`() {
            // when
            val result = typ23ValueRecord(typ23ValueFlags = 0x01).parseIpeTyp23ValueRecord()

            // then
            result.shouldBeTypeOf<IpeTyp23ValueRecord>()
            result.autoRenew shouldBe true
            result.usedChecked shouldBe false
        }

        @Test
        fun `decodes the used checked flag from bit 1`() {
            // when
            val result = typ23ValueRecord(typ23ValueFlags = 0x02).parseIpeTyp23ValueRecord()

            // then
            result.shouldBeTypeOf<IpeTyp23ValueRecord>()
            result.autoRenew shouldBe false
            result.usedChecked shouldBe true
        }
    }

    @Nested
    inner class IpeTyp23ValueRecordDataGroupParsing {
        @Test
        fun `parses a typ 23 ipe with a value record data group`() {
            // given
            val ipe = typ23Payload(1, OptionalElements())
            val group =
                valueRecordDataGroup(
                    1,
                    listOf(
                        typ23ValueRecord(transactionSequenceNumber = 1, countRemainingRidesJourneys = 3),
                        typ23ValueRecord(transactionSequenceNumber = 2, countRemainingRidesJourneys = 2),
                    ),
                )

            // when
            val result = parseTyp23WithValueGroups(ipe, listOf(group))

            // then
            val parsed =
                result.valueRecordDataGroups
                    .shouldNotBeNull()
                    .single()
                    .shouldBeTypeOf<ValueRecordDataGroup.Parsed>()
            parsed.header.formatRevision shouldBe 9
            parsed.header.length shouldBe 8
            parsed.valueRecords.map { (it as IpeTyp23ValueRecord).countRemainingRidesJourneys } shouldBe listOf(3, 2)
        }

        @Test
        fun `parses the maximum number of value records`() {
            // given
            val group =
                valueRecordDataGroup(
                    1,
                    (1..5).map { typ23ValueRecord(transactionSequenceNumber = it) },
                )

            // when
            val result = parseTyp23WithValueGroups(typ23Payload(1, OptionalElements()), listOf(group))

            // then
            val parsed =
                result.valueRecordDataGroups
                    .shouldNotBeNull()
                    .single()
                    .shouldBeTypeOf<ValueRecordDataGroup.Parsed>()
            parsed.valueRecords.map { (it as IpeTyp23ValueRecord).transactionSequenceNumber } shouldBe
                listOf(1, 2, 3, 4, 5)
        }

        @Test
        fun `leaves value groups null when the directory entry has none`() {
            // when
            val result = parseTyp23(typ23Payload(1, OptionalElements()))

            // then
            result.valueRecordDataGroups.shouldBeNull()
        }

        @Test
        fun `parses both copies of a value record data group`() {
            // given
            val ipe = typ23Payload(1, OptionalElements())
            val groupA = valueRecordDataGroup(1, listOf(typ23ValueRecord(transactionSequenceNumber = 1)))
            val groupB = valueRecordDataGroup(1, listOf(typ23ValueRecord(transactionSequenceNumber = 2)))

            // when
            val result = parseTyp23WithValueGroups(ipe, listOf(groupA, groupB))

            // then
            val groups = result.valueRecordDataGroups.shouldNotBeNull()
            groups.size shouldBe 2
            groups.forEach { it.shouldBeTypeOf<ValueRecordDataGroup.Parsed>() }
            (groups[0] as ValueRecordDataGroup.Parsed)
                .valueRecords
                .single()
                .shouldBeTypeOf<IpeTyp23ValueRecord>()
                .transactionSequenceNumber shouldBe 1
            (groups[1] as ValueRecordDataGroup.Parsed)
                .valueRecords
                .single()
                .shouldBeTypeOf<IpeTyp23ValueRecord>()
                .transactionSequenceNumber shouldBe 2
        }

        @Test
        fun `keeps the ipe when a value group has an unsupported format revision`() {
            // given
            val group = valueRecordDataGroup(1, listOf(typ23ValueRecord()), vgFormatRevision = 10)

            // when
            val result = parseTyp23WithValueGroups(typ23Payload(1, OptionalElements()), listOf(group))

            // then
            val unparsed =
                result.valueRecordDataGroups
                    .shouldNotBeNull()
                    .single()
                    .shouldBeTypeOf<ValueRecordDataGroup.Unparsed>()
            unparsed.reason shouldBe ValueRecordParseFailureReason.MalformedData
        }

        @Test
        fun `rejects value records that overrun VGLength`() {
            // given two records in the buffer but a VGLength that only covers one
            val group =
                valueRecordDataGroup(1, listOf(typ23ValueRecord(), typ23ValueRecord()))
                    .withByte(0) { (it and 0x03) or (5 shl 2) }

            // expect
            parseSingleGroup(group).shouldBeTypeOf<ValueRecordDataGroup.Unparsed>()
        }

        @Test
        fun `rejects a VGLength longer than the data`() {
            // given
            val group =
                valueRecordDataGroup(1, listOf(typ23ValueRecord()))
                    .withByte(0) { (it and 0x03) or (6 shl 2) }

            // expect
            parseSingleGroup(group).shouldBeTypeOf<ValueRecordDataGroup.Unparsed>()
        }

        @Test
        fun `rejects non-zero value group padding`() {
            // given one record ends at byte 17 of 20
            val group = valueRecordDataGroup(1, listOf(typ23ValueRecord())).withByte(19) { 0x01 }

            // expect
            parseSingleGroup(group).shouldBeTypeOf<ValueRecordDataGroup.Unparsed>()
        }

        @Test
        fun `ignores bytes beyond VGLength`() {
            // given
            val bytes = valueRecordDataGroup(1, listOf(typ23ValueRecord())).toByteArray() + ByteArray(16) { 1 }
            val group = ByteString(*bytes)

            // expect
            parseSingleGroup(group).shouldBeTypeOf<ValueRecordDataGroup.Parsed>()
        }

        @Test
        fun `preserves a value group extension`() {
            // given the VGX bit (bit 4 of byte 1) is set and bytes follow the record
            val group =
                valueRecordDataGroup(1, listOf(typ23ValueRecord()))
                    .withByte(1) { it or 0x10 }
                    .withByte(17) { 0x04 }
                    .withByte(19) { 0x7F }

            // when
            val result = parseSingleGroup(group)

            // then
            result.shouldBeTypeOf<ValueRecordDataGroup.Parsed>().extension shouldBe
                ValueGroupExtension.Unparsed(
                    "04007F".hexToByteString(),
                    ValueGroupExtensionParseFailureReason.UnsupportedReference,
                )
        }

        @Test
        fun `rejects a VGBitMap with a gap in its records`() {
            // given VGBitMap 101000
            val group =
                valueRecordDataGroup(1, listOf(typ23ValueRecord(), typ23ValueRecord()))
                    .withByte(0) { (it and 0xFC) or 0x02 }
                    .withByte(1) { (it and 0x0F) or 0x80 }

            // expect
            parseSingleGroup(group).shouldBeTypeOf<ValueRecordDataGroup.Unparsed>()
        }

        @Test
        fun `returns no value groups when the flag is set but none follow`() {
            // when
            val result = parseTyp23WithValueGroups(typ23Payload(1, OptionalElements()), emptyList())

            // then
            result.valueRecordDataGroups.shouldNotBeNull().shouldBeEmpty()
        }

        @Test
        fun `ignores trailing groups when the flag is not set`() {
            // given
            val group = valueRecordDataGroup(1, listOf(typ23ValueRecord()))

            // when
            val result =
                listOf(typ23Payload(1, OptionalElements()), group)
                    .parseIpeTyp23(entryIndex = 1, entry = ipeDirEntry(typ = 23))

            // then
            result.valueRecordDataGroups.shouldBeNull()
        }

        private fun parseSingleGroup(group: ByteString) =
            parseTyp23WithValueGroups(typ23Payload(1, OptionalElements()), listOf(group))
                .valueRecordDataGroups
                .shouldNotBeNull()
                .single()

        private fun ByteString.withByte(
            index: Int,
            change: (Int) -> Int,
        ): ByteString {
            val bytes = toByteArray()
            bytes[index] = change(bytes[index].toInt() and 0xFF).toByte()
            return ByteString(*bytes)
        }

        @Test
        fun `keeps the ipe when a value group is malformed`() {
            // given
            val group = valueRecordDataGroup(1, listOf(typ23ValueRecord())).substring(0, 10)

            // when
            val result = parseTyp23WithValueGroups(typ23Payload(1, OptionalElements()), listOf(group))

            // then
            val unparsed =
                result.valueRecordDataGroups
                    .shouldNotBeNull()
                    .single()
                    .shouldBeTypeOf<ValueRecordDataGroup.Unparsed>()
            unparsed.reason shouldBe ValueRecordParseFailureReason.MalformedData
            unparsed.payload shouldBe group
        }
    }

    @Test
    fun `reads party sizes as unsigned bytes`() {
        // when
        val result = parseTyp23(typ23Payload(1, OptionalElements(), partySizeAdult = 200))

        // then
        result.shouldBeTypeOf<IpeTyp23>()
        result.partySizeAdult shouldBe 200
    }

    @Test
    fun `reports an unsupported format revision`() {
        // given
        val bytes = typ23Payload(1, OptionalElements()).toByteArray()
        bytes[1] = ((bytes[1].toInt() and 0xF0) or 0x04).toByte()

        // expect
        val result =
            shouldThrow<IllegalArgumentException> {
                parseTyp23(ByteString(*bytes))
            }
        result.message shouldBe "unsupported IPEFormatRevision 4"
    }

    @Test
    fun `reports non-zero padding`() {
        // given
        val bytes = typ23Payload(1, OptionalElements()).toByteArray()
        bytes[27] = 0x01

        // expect
        val result =
            shouldThrow<IllegalArgumentException> {
                parseTyp23(ByteString(*bytes))
            }
        result.message shouldBe "Non-zero padding byte in 01"
    }

    private data class OptionalElements(
        val optionalGroup: OptionalGroup? = null,
        val origin1: String? = null,
        val destination1: String? = null,
        val routeCode: String? = null,
        val iin: String? = null,
    )

    private object OptionalGroup

    private fun typ23Payload(
        ifr: Int,
        optional: OptionalElements,
        partySizeAdult: Int = 1,
    ): ByteString {
        if (ifr > 1) {
            val fields = listOf(optional.routeCode, optional.destination1, optional.origin1)
            require(fields.all { it == null } || fields.none { it == null }) {
                "routeCode, destination1, and origin1 must all be present or all be null"
            }
        } else {
            require(optional.routeCode == null) { "routeCode is not present in IFR 1" }
        }

        var bitMap = 0
        if (optional.iin != null) bitMap = bitMap or 0x01
        if (ifr == 1) {
            if (optional.destination1 != null) bitMap = bitMap or 0x02
            if (optional.origin1 != null) bitMap = bitMap or 0x04
        } else if (optional.routeCode != null) {
            bitMap = bitMap or 0x02
        }
        if (optional.optionalGroup != null) bitMap = bitMap or 0x08

        val amountPaid = if (ifr == 1) 0x1234 else 0x01020304
        val valueOfRideJourney = if (ifr == 3) 0x01020304 else 0x0BB8
        return ByteString(
            IpeBuilder()
                .apply {
                    appendBits(0, 6) // IPELength, rewritten below
                    appendBits(bitMap, 6) // IPEBitMap
                    appendBits(ifr, 4) // IPEFormatRevision
                    appendBits(0x13, 8) // RemoveDate
                    appendBits(0x1234, 16) // ProductRetailer
                    appendBits(0x02, 8) // TYP23Flags
                    appendBits(0, 2) // RFU
                    appendBits(15, 6) // PassbackTime
                    appendBits(0, 2) // RFU
                    appendBits(0x03E8, 14) // IssueDate
                    if (ifr == 3) {
                        appendBits(1, 24) // ValidityStartDTS
                    }
                    appendBits(7, 5) // ValidityCode
                    appendBits(900, 11) // ExpiryTime
                    appendBits(0, 5) // RFU
                    appendBits(5, 3) // Class
                    appendBits(partySizeAdult, 8) // PartySizeAdult
                    appendBits(2, 8) // PartySizeChild
                    appendBits(3, 8) // PartySizeConcession
                    appendBits(0, 4) // RFU
                    appendBits(0x05, 4) // AmountPaidCurrencyCode
                    if (ifr == 1) {
                        appendBits(amountPaid, 16)
                    } else {
                        appendWord(amountPaid.toLong()) // AmountPaid
                    }
                    appendBits(0x01, 4) // AmountPaidMethodOfPayment
                    appendBits(0x123, 12) // AmountPaidVATSalesTax
                    appendWord(0x0A0B0C0D) // PhotocardNumber
                    appendBits(0x22, 8) // PromotionCode
                    appendBits(0xBEEF, 16) // CPICC
                    if (ifr == 3) {
                        appendBits(6, 8) // AutoRenewQuantity
                    }
                    optional.optionalGroup?.let {
                        appendBits(0, 4) // RFU
                        appendBits(3, 4) // TYP23Mode
                        appendBits(4, 8) // MaxTransfers
                        appendBits(60, 8) // TimeLimit
                        if (ifr == 3) {
                            appendWord(valueOfRideJourney.toLong()) // ValueOfRideJourney
                        } else {
                            appendBits(valueOfRideJourney, 16) // ValueOfRideJourney
                        }
                        appendBits(0, 4) // RFU
                        appendBits(0x0A, 4) // ValueOfRideJourneyCurrencyCode
                    }
                    optional.routeCode?.let { appendHex(it) }
                    optional.origin1?.let { appendHex(it) }
                    optional.destination1?.let { appendHex(it) }

                    val bodyBytes = (bitOffset + 7) / 8
                    val unpaddedBytes = bodyBytes + if (optional.iin != null) 3 else 0
                    val totalBytes = (unpaddedBytes + 3) / 4 * 4
                    this.bitOffset = (totalBytes - 3) * 8

                    optional.iin?.let { appendHex(it) }

                    val ipeLength = totalBytes / 4
                    writeBitsAt(targetBitOffset = 0, value = ipeLength, count = 6)
                }.bytes,
        )
    }
}
