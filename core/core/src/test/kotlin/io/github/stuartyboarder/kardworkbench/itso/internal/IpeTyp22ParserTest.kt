package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22IdentityDocument
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22IdentityDocumentType
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Payload
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Type
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentAmount
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.Percentage
import io.github.stuartyboarder.kardworkbench.itso.api.TransactionType
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.internal.DateDecoder.decodeDate
import io.github.stuartyboarder.kardworkbench.itso.internal.DateDecoder.decodeDateTime
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.datetime.LocalDateTime
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

private fun parseTyp22(payload: ByteString) =
    listOf(payload).parseIpeTyp22(entryIndex = 1, entry = ipeDirEntry(typ = 22))

private fun parseTyp22WithValueGroups(
    ipe: ByteString,
    valueGroups: List<ByteString>,
) = (listOf(ipe) + valueGroups).parseIpeTyp22(
    entryIndex = 1,
    entry = ipeDirEntry(typ = 22, valueGroupPresent = true),
)

private fun valueRecordDataGroup(
    records: List<ByteString>,
    vgFormatRevision: Int,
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

private fun typ22ValueRecord(
    transactionType: Int = 0x1,
    transactionSequenceNumber: Int = 0x222,
    dateTimeStamp: Int = 0x333333,
    isamIdModifier: Int = 0x44444444,
    actionSequenceNumber: Int = 0x55,
    numberRemainingPasses: Int = 0x15,
    typ22ValueFlags: Int = 0x03,
    expiryDateSp: Int = 1000,
    expiryDateCurrent: Int = 2000,
) = ByteString(
    IpeBuilder(15)
        .apply {
            appendBits(transactionType, 4)
            appendBits(transactionSequenceNumber, 12)
            appendBits(dateTimeStamp, 24)
            appendWord(isamIdModifier.toLong())
            appendByte(actionSequenceNumber)
            appendBits(numberRemainingPasses, 6)
            appendBits(typ22ValueFlags, 6)
            appendBits(expiryDateSp, 14)
            appendBits(expiryDateCurrent, 14)
        }.bytes,
)

private const val ALL_TYP22_FLAGS = 0xFFFF

private fun assertMandatoryFields(
    result: IpeTyp22,
    ifr: Int,
    flags: Int,
) {
    assertSoftly(result) {
        ipeHeader.formatRevision shouldBe ifr
        removeDate shouldBe 0x13
        productRetailer shouldBe 0x1234
        typ22Flags.raw shouldBe flags
        typ22Flags.transferable shouldBe true
        typ22Flags.printTicket shouldBe true
        typ22Flags.printReceipt shouldBe true
        typ22Flags.offPeakOnly shouldBe true
        typ22Flags.validAmWeekdays shouldBe true
        typ22Flags.validPmWeekdays shouldBe true
        typ22Flags.validAmSaturdays shouldBe true
        typ22Flags.validPmSaturdays shouldBe true
        typ22Flags.validAmSundays shouldBe true
        typ22Flags.validPmSundays shouldBe true
        typ22Flags.validPublicHoliday shouldBe true
        passbackTimeMinutes shouldBe 15
        issueDate.toString() shouldBe "1999-09-28 (03E8)"
        expiryTime shouldBe 900
        autoRenewQuantity shouldBe 6
        classCode shouldBe 5
        validityCode shouldBe 7
        if (ifr == 3) {
            validityStartDts.shouldBeNull()
            validityStartDate.toString() shouldBe "1999-09-28 (03E8)"
            validityStartTime shouldBe 900
            typ22Flags.treatmentOfExpiredSp shouldBe true
        } else {
            validityStartDts shouldBe ItsoDateTime.Valid(LocalDateTime(2028, 11, 24, 20, 17), rawBits = 1)
            validityStartDate.shouldBeNull()
            validityStartTime.shouldBeNull()
            typ22Flags.treatmentOfExpiredSp.shouldBeNull()
        }
        promotionCode shouldBe 0x22
        validOnDayCode shouldBe 0x3E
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
    }
}

class IpeTyp22ParserTest {
    @Nested
    inner class IpeTyp22FormatRevision1 {
        @Test
        fun `parses a typ 22 ifr 1 with no optional fields`() {
            // when
            val result = parseTyp22(typ22Payload(1, OptionalElements(), flags = 0))

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertSoftly(result) {
                ipeHeader.length shouldBe 7
                ipeHeader.bitMap shouldBe 0
                removeDate shouldBe 0x13
                typ22Flags.raw shouldBe 0
                typ22Flags.transferable shouldBe false
                typ22Flags.printTicket shouldBe false
                typ22Flags.printReceipt shouldBe false
                typ22Flags.treatmentOfExpiredSp.shouldBeNull()
                typ22Flags.offPeakOnly shouldBe false
                typ22Flags.validPublicHoliday shouldBe false
                validityStartDts shouldBe ItsoDateTime.Valid(LocalDateTime(2028, 11, 24, 20, 17), rawBits = 1)
                cpicc.shouldBeNull()
                passDuration.shouldBeNull()
                passDurationCode.shouldBeNull()
                expiryDateSpDuration.shouldBeNull()
                routeCode.shouldBeNull()
                validAtOrFrom.shouldBeNull()
                validTo.shouldBeNull()
                identityDocument.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 22 ifr 1 with every optional field`() {
            // when
            val result =
                parseTyp22(
                    typ22Payload(
                        1,
                        OptionalElements(
                            cpicc = 0xBEEF,
                            validAtOrFrom = "CB0430303030",
                            validTo = "CB0431313131",
                            passDuration = 30,
                            iin = "633597",
                        ),
                        flags = ALL_TYP22_FLAGS,
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertMandatoryFields(result, ifr = 1, flags = ALL_TYP22_FLAGS)
            assertSoftly(result) {
                ipeHeader.length shouldBe 11
                ipeHeader.bitMap shouldBe 0x1F
                cpicc shouldBe 0xBEEF
                passDuration shouldBe 30
                validAtOrFrom shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                validTo shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                routeCode.shouldBeNull()
                passDurationCode.shouldBeNull()
                expiryDateSpDuration.shouldBeNull()
                identityDocument.shouldBeNull()
                iin shouldBe "633597"
            }
        }

        @Test
        fun `parses a typ 22 ifr 1 with only a validity start location`() {
            // when
            val result =
                parseTyp22(
                    typ22Payload(
                        1,
                        OptionalElements(validAtOrFrom = "CB0430303030"),
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0x02
                validAtOrFrom shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                validTo.shouldBeNull()
                passDuration.shouldBeNull()
                cpicc.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 22 ifr 1 with only a validity end location`() {
            // when
            val result =
                parseTyp22(
                    typ22Payload(
                        1,
                        OptionalElements(validTo = "CB0431313131"),
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0x04
                validTo shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                validAtOrFrom.shouldBeNull()
                passDuration.shouldBeNull()
                cpicc.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 22 ifr 1 with only a pass duration`() {
            // when
            val result = parseTyp22(typ22Payload(1, OptionalElements(passDuration = 30)))

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0x08
                passDuration shouldBe 30
                validAtOrFrom.shouldBeNull()
                validTo.shouldBeNull()
                cpicc.shouldBeNull()
                iin.shouldBeNull()
            }
        }
    }

    @Nested
    inner class IpeTyp22FormatRevision2 {
        @Test
        fun `parses a typ 22 ifr 2 with no optional fields`() {
            // when
            val result = parseTyp22(typ22Payload(2, OptionalElements(), flags = 0))

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertSoftly(result) {
                ipeHeader.length shouldBe 7
                ipeHeader.bitMap shouldBe 0
                typ22Flags.raw shouldBe 0
                validityStartDts shouldBe ItsoDateTime.Valid(LocalDateTime(2028, 11, 24, 20, 17), rawBits = 1)
                cpicc.shouldBeNull()
                passDuration.shouldBeNull()
                routeCode.shouldBeNull()
                validAtOrFrom.shouldBeNull()
                validTo.shouldBeNull()
                identityDocument.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 22 ifr 2 with every optional field`() {
            // when
            val result =
                parseTyp22(
                    typ22Payload(
                        2,
                        OptionalElements(
                            cpicc = 0xBEEF,
                            passDuration = 30,
                            routeCode = "0102030405",
                            validAtOrFrom = "CB0430303030",
                            validTo = "CB0431313131",
                            iin = "633597",
                        ),
                        flags = ALL_TYP22_FLAGS,
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertMandatoryFields(result, ifr = 2, flags = ALL_TYP22_FLAGS)
            assertSoftly(result) {
                ipeHeader.length shouldBe 13
                ipeHeader.bitMap shouldBe 0x1B
                cpicc shouldBe 0xBEEF
                passDuration shouldBe 30
                routeCode shouldBe ByteString(1, 2, 3, 4, 5)
                validAtOrFrom shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                validTo shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                passDurationCode.shouldBeNull()
                expiryDateSpDuration.shouldBeNull()
                identityDocument.shouldBeNull()
                iin shouldBe "633597"
            }
        }

        @Test
        fun `parses a typ 22 ifr 2 with only a route and validity area`() {
            // when
            val result =
                parseTyp22(
                    typ22Payload(
                        2,
                        OptionalElements(
                            routeCode = "0102030405",
                            validAtOrFrom = "CB0430303030",
                            validTo = "CB0431313131",
                        ),
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0x02
                routeCode shouldBe ByteString(1, 2, 3, 4, 5)
                validAtOrFrom shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                validTo shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                passDuration.shouldBeNull()
                cpicc.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 22 ifr 2 with only a pass duration`() {
            // when
            val result = parseTyp22(typ22Payload(2, OptionalElements(passDuration = 30)))

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0x08
                passDuration shouldBe 30
                routeCode.shouldBeNull()
                validAtOrFrom.shouldBeNull()
                validTo.shouldBeNull()
                cpicc.shouldBeNull()
                iin.shouldBeNull()
            }
        }
    }

    @Nested
    inner class IpeTyp22FormatRevision3 {
        @Test
        fun `parses a typ 22 ifr 3 with no optional fields`() {
            // when
            val result = parseTyp22(typ22Payload(3, OptionalElements(), flags = 0))

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertSoftly(result) {
                ipeHeader.length shouldBe 8
                ipeHeader.bitMap shouldBe 0
                typ22Flags.raw shouldBe 0
                validityStartDts.shouldBeNull()
                validityStartDate.toString() shouldBe "1999-09-28 (03E8)"
                validityStartTime shouldBe 900
                cpicc.shouldBeNull()
                passDuration.shouldBeNull()
                passDurationCode.shouldBeNull()
                expiryDateSpDuration.shouldBeNull()
                routeCode.shouldBeNull()
                validAtOrFrom.shouldBeNull()
                validTo.shouldBeNull()
                identityDocument.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 22 ifr 3 with every optional field`() {
            // when
            val result =
                parseTyp22(
                    typ22Payload(
                        3,
                        OptionalElements(
                            cpicc = 0xBEEF,
                            passDurationCode = 1,
                            passDuration = 12,
                            expiryDateSpDuration = 365,
                            routeCode = "0102030405",
                            validAtOrFrom = "CB0430303030",
                            validTo = "CB0431313131",
                            identityDocument = IdentityDocument(type = 2, value = "414243"),
                            iin = "633597",
                        ),
                        flags = ALL_TYP22_FLAGS,
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertMandatoryFields(result, ifr = 3, flags = ALL_TYP22_FLAGS)
            assertSoftly(result) {
                ipeHeader.length shouldBe 15
                ipeHeader.bitMap shouldBe 0x1F
                cpicc shouldBe 0xBEEF
                passDurationCode shouldBe 1
                passDuration shouldBe 12
                expiryDateSpDuration shouldBe 365
                routeCode shouldBe ByteString(1, 2, 3, 4, 5)
                validAtOrFrom shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("0000"))
                validTo shouldBe Loc1(Loc1Type.SHORT_RAIL_NLC, Loc1Payload.ShortRailNlc("1111"))
                identityDocument shouldBe
                    IpeTyp22IdentityDocument(
                        rawType = 2,
                        type = IpeTyp22IdentityDocumentType.Ascii,
                        length = 3,
                        value = "414243".hexToByteString(),
                    )
                iin shouldBe "633597"
            }
        }

        @Test
        fun `parses a typ 22 ifr 3 with only an identity document`() {
            // when
            val result =
                parseTyp22(
                    typ22Payload(
                        3,
                        OptionalElements(
                            identityDocument = IdentityDocument(type = 1, value = "AABBCC"),
                        ),
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0x04
                identityDocument shouldBe
                    IpeTyp22IdentityDocument(
                        rawType = 1,
                        type = IpeTyp22IdentityDocumentType.Hex,
                        length = 3,
                        value = "AABBCC".hexToByteString(),
                    )
                routeCode.shouldBeNull()
                validAtOrFrom.shouldBeNull()
                validTo.shouldBeNull()
                passDurationCode.shouldBeNull()
                passDuration.shouldBeNull()
                expiryDateSpDuration.shouldBeNull()
                cpicc.shouldBeNull()
                iin.shouldBeNull()
            }
        }

        @Test
        fun `parses a typ 22 ifr 3 with only a pass duration`() {
            // when
            val result =
                parseTyp22(
                    typ22Payload(
                        3,
                        OptionalElements(
                            passDurationCode = 2,
                            passDuration = 3,
                            expiryDateSpDuration = 180,
                        ),
                    ),
                )

            // then
            result.shouldBeTypeOf<IpeTyp22>()
            assertSoftly(result) {
                ipeHeader.bitMap shouldBe 0x08
                passDurationCode shouldBe 2
                passDuration shouldBe 3
                expiryDateSpDuration shouldBe 180
                routeCode.shouldBeNull()
                validAtOrFrom.shouldBeNull()
                validTo.shouldBeNull()
                identityDocument.shouldBeNull()
                cpicc.shouldBeNull()
                iin.shouldBeNull()
            }
        }
    }

    @Nested
    inner class IpeTyp22ValueRecordParsing {
        @Test
        fun `parses a typ 22 value record`() {
            // given
            val valueRecord = typ22ValueRecord()

            // when
            val result = valueRecord.parseIpeTyp22ValueRecord()

            // then
            result.shouldBeTypeOf<IpeTyp22ValueRecord>()
            assertSoftly(result) {
                transactionType shouldBe TransactionType.Sale
                transactionSequenceNumber shouldBe 0x222
                dateTimeStamp shouldBe 0x333333.decodeDateTime()
                isamIdModifier shouldBe "44444444".hexToByteString()
                actionSequenceNumber shouldBe 0x55
                numberRemainingPasses shouldBe 0x15
                typ22ValueFlags.raw shouldBe 0x03
                typ22ValueFlags.autoRenewEnabled shouldBe true
                typ22ValueFlags.storedTicketsEnabled shouldBe true
                expiryDateSp shouldBe 1000.decodeDate()
                expiryDateCurrent shouldBe 2000.decodeDate()
            }
        }
    }

    @Nested
    inner class IpeTyp22ValueRecordDataGroupParsing {
        @Test
        fun `parses a typ 22 ipe with a value record data group`() {
            // given
            val ipe = typ22Payload(1, OptionalElements())
            val group =
                valueRecordDataGroup(
                    listOf(
                        typ22ValueRecord(transactionSequenceNumber = 1, numberRemainingPasses = 3),
                        typ22ValueRecord(transactionSequenceNumber = 2, numberRemainingPasses = 2),
                    ),
                    vgFormatRevision = 9,
                )

            // when
            val result = parseTyp22WithValueGroups(ipe, listOf(group))

            // then
            val parsed =
                result.valueRecordDataGroups
                    .shouldNotBeNull()
                    .single()
                    .shouldBeTypeOf<ValueRecordDataGroup.Parsed>()
            parsed.header.formatRevision shouldBe 9
            parsed.header.length shouldBe 8
            parsed.valueRecords.map { (it as IpeTyp22ValueRecord).numberRemainingPasses } shouldBe listOf(3, 2)
        }

        @Test
        fun `leaves value groups null when the directory entry has none`() {
            // when
            val result = parseTyp22(typ22Payload(1, OptionalElements()))

            // then
            result.valueRecordDataGroups.shouldBeNull()
        }

        @Test
        fun `keeps the ipe when a typ 22 value group is malformed`() {
            // given
            val group =
                valueRecordDataGroup(listOf(typ22ValueRecord()), vgFormatRevision = 9)
                    .substring(0, 10)

            // when
            val result = parseTyp22WithValueGroups(typ22Payload(1, OptionalElements()), listOf(group))

            // then
            val unparsed =
                result.valueRecordDataGroups
                    .shouldNotBeNull()
                    .single()
                    .shouldBeTypeOf<ValueRecordDataGroup.Unparsed>()
            unparsed.reason shouldBe ValueRecordParseFailureReason.MalformedData
            unparsed.payload shouldBe group
        }

        @Test
        fun `keeps the ipe when a typ 22 value group has an unsupported format revision`() {
            // given
            val group =
                valueRecordDataGroup(listOf(typ22ValueRecord()), vgFormatRevision = 10)

            // when
            val result = parseTyp22WithValueGroups(typ22Payload(1, OptionalElements()), listOf(group))

            // then
            val unparsed =
                result.valueRecordDataGroups
                    .shouldNotBeNull()
                    .single()
                    .shouldBeTypeOf<ValueRecordDataGroup.Unparsed>()
            unparsed.reason shouldBe ValueRecordParseFailureReason.MalformedData
        }
    }

    @Test
    fun `reports an unsupported bit map`() {
        // given
        val bytes = typ22Payload(1, OptionalElements()).toByteArray()
        bytes[0] = (bytes[0].toInt() or 0x02).toByte()

        // expect
        val result =
            shouldThrow<IllegalArgumentException> {
                parseTyp22(ByteString(*bytes))
            }
        result.message shouldBe "unsupported IPEBitMap 20"
    }

    @Test
    fun `reports an unsupported format revision`() {
        // given
        val bytes = typ22Payload(1, OptionalElements()).toByteArray()
        bytes[1] = ((bytes[1].toInt() and 0xF0) or 0x04).toByte()

        // expect
        val result =
            shouldThrow<IllegalArgumentException> {
                parseTyp22(ByteString(*bytes))
            }
        result.message shouldBe "unsupported IPEFormatRevision 4"
    }

    @Test
    fun `returns unparsed data when the ipe format revision is unsupported`() {
        // given
        val bytes = typ22Payload(1, OptionalElements()).toByteArray()
        bytes[1] = ((bytes[1].toInt() and 0xF0) or 0x04).toByte()
        val payload = ByteString(*bytes)

        // when
        val result =
            listOf(payload).parseIpeData(
                entryIndex = 1,
                entry = ipeDirEntry(typ = 22),
            )

        // then
        val unparsed = result.shouldBeTypeOf<IpeData.UnparsedIpeData>()
        unparsed.reason shouldBe IpeParseFailureReason.MalformedData
        unparsed.payload shouldBe payload
    }

    @Test
    fun `returns unparsed data when the ipe is truncated`() {
        // given
        val payload = typ22Payload(1, OptionalElements()).substring(0, 10)

        // when
        val result =
            listOf(payload).parseIpeData(
                entryIndex = 1,
                entry = ipeDirEntry(typ = 22),
            )

        // then
        val unparsed = result.shouldBeTypeOf<IpeData.UnparsedIpeData>()
        unparsed.reason shouldBe IpeParseFailureReason.MalformedData
        unparsed.payload shouldBe payload
    }

    private data class OptionalElements(
        val cpicc: Int? = null,
        val validAtOrFrom: String? = null,
        val validTo: String? = null,
        val passDuration: Int? = null,
        val routeCode: String? = null,
        val passDurationCode: Int? = null,
        val expiryDateSpDuration: Int? = null,
        val identityDocument: IdentityDocument? = null,
        val iin: String? = null,
    )

    private data class IdentityDocument(
        val type: Int,
        val value: String,
    )

    private fun typ22Payload(
        ifr: Int,
        optional: OptionalElements,
        flags: Int = 0,
    ): ByteString {
        val routeGroup = listOf(optional.routeCode, optional.validAtOrFrom, optional.validTo)
        val passDurationGroup =
            listOf(optional.passDurationCode, optional.passDuration, optional.expiryDateSpDuration)

        require(
            when (ifr) {
                1 -> {
                    optional.routeCode == null &&
                        optional.passDurationCode == null &&
                        optional.expiryDateSpDuration == null &&
                        optional.identityDocument == null
                }
                2 -> {
                    routeGroup.all { it == null } || routeGroup.none { it == null }
                }
                3 -> {
                    (routeGroup.all { it == null } || routeGroup.none { it == null }) &&
                        (passDurationGroup.all { it == null } || passDurationGroup.none { it == null })
                }
                else -> {
                    false
                }
            },
        ) { "optional elements are not consistent with IFR $ifr" }

        var bitMap = 0
        if (optional.iin != null) bitMap = bitMap or 0x01
        when (ifr) {
            1 -> {
                if (optional.validAtOrFrom != null) bitMap = bitMap or 0x02
                if (optional.validTo != null) bitMap = bitMap or 0x04
                if (optional.passDuration != null) bitMap = bitMap or 0x08
            }
            2 -> {
                if (routeGroup.none { it == null }) bitMap = bitMap or 0x02
                if (optional.passDuration != null) bitMap = bitMap or 0x08
            }
            3 -> {
                if (routeGroup.none { it == null }) bitMap = bitMap or 0x02
                if (optional.identityDocument != null) bitMap = bitMap or 0x04
                if (passDurationGroup.none { it == null }) bitMap = bitMap or 0x08
            }
        }
        if (optional.cpicc != null) bitMap = bitMap or 0x10

        return ByteString(
            IpeBuilder()
                .apply {
                    appendBits(0, 6) // IPELength, rewritten below
                    appendBits(bitMap, 6) // IPEBitMap
                    appendBits(ifr, 4) // IPEFormatRevision
                    appendBits(0x13, 8) // RemoveDate
                    appendBits(0x1234, 16) // ProductRetailer
                    appendBits(flags, 16) // TYP22Flags
                    appendBits(0, 2) // RFU
                    appendBits(15, 6) // PassbackTime
                    appendBits(0x03E8, 14) // IssueDate
                    appendBits(900, 11) // ExpiryTime
                    appendBits(0, 1) // RFU
                    appendBits(6, 6) // AutoRenewQuantity
                    appendBits(5, 3) // Class
                    appendBits(7, 5) // ValidityCode
                    if (ifr == 3) {
                        appendBits(0, 2) // RFU
                        appendBits(0x03E8, 14) // ValidityStartDate
                        appendBits(0, 5) // RFU
                        appendBits(900, 11) // ValidityStartTime
                    } else {
                        appendBits(1, 24) // ValidityStartDTS
                    }
                    appendBits(0x22, 8) // PromotionCode
                    appendBits(0x3E, 8) // ValidOnDayCode
                    appendBits(1, 8) // PartySizeAdult
                    appendBits(2, 8) // PartySizeChild
                    appendBits(3, 8) // PartySizeConcession
                    appendBits(0, 4) // RFU
                    appendBits(0x05, 4) // AmountPaidCurrencyCode
                    if (ifr == 1) {
                        appendBits(0x1234, 16) // AmountPaid
                    } else {
                        appendWord(0x01020304) // AmountPaid
                    }
                    appendBits(0x01, 4) // AmountPaidMethodOfPayment
                    appendBits(0x123, 12) // AmountPaidVATSalesTax

                    optional.cpicc?.let { appendBits(it, 16) }

                    when (ifr) {
                        1 -> {
                            optional.validAtOrFrom?.let { appendHex(it) }
                            optional.validTo?.let { appendHex(it) }
                            optional.passDuration?.let { appendBits(it, 8) }
                        }
                        2 -> {
                            optional.passDuration?.let { appendBits(it, 8) }
                            optional.routeCode?.let { appendHex(it) }
                            optional.validAtOrFrom?.let { appendHex(it) }
                            optional.validTo?.let { appendHex(it) }
                        }
                        3 -> {
                            optional.passDurationCode?.let { appendBits(it, 4) }
                            optional.passDuration?.let { appendBits(it, 12) }
                            optional.expiryDateSpDuration?.let { appendBits(it, 16) }
                            optional.routeCode?.let { appendHex(it) }
                            optional.validAtOrFrom?.let { appendHex(it) }
                            optional.validTo?.let { appendHex(it) }
                            optional.identityDocument?.let {
                                appendBits(it.type, 3)
                                appendBits(it.value.length / 2, 5)
                                appendHex(it.value)
                            }
                        }
                    }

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
