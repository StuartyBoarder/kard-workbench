package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.Amount
import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Payload
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Type
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.Percentage
import io.github.stuartyboarder.kardworkbench.itso.api.TransactionType
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketRecord
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketRecordFailureReason
import io.github.stuartyboarder.kardworkbench.itso.internal.DateDecoder.decodeDateTime
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

private fun parsed(record: ByteString) =
    record.parseTransientTicketRecord().shouldBeTypeOf<TransientTicketRecord.Parsed>()

private fun unparsed(record: ByteString) =
    record.parseTransientTicketRecord().shouldBeTypeOf<TransientTicketRecord.Unparsed>()

private fun hex(value: String) = value.hexToByteString().toByteArray()

class TransientTicketRecordParserTest {
    @Test
    fun `parses a record with only the standard group`() {
        // when
        val result = parsed(ttRecord())

        // then
        assertSoftly(result) {
            header.length shouldBe 2
            header.formatRevision shouldBe 1
            bitMap shouldBe 0
            transactionType shouldBe TransactionType.CheckIn
            dateTimeStamp shouldBe TT_DTS.decodeDateTime()
            amountPaid.shouldBeNull()
            destination.shouldBeNull()
            ipePointer.shouldBeNull()
            origin.shouldBeNull()
            routingCode.shouldBeNull()
            iin.shouldBeNull()
            candidateIpes.shouldBeNull()
            entry.shouldBeNull()
            entryOperator.shouldBeNull()
            userDefined.shouldBeNull()
        }
    }

    @Test
    fun `reads the instance id and seal that follow the data group`() {
        // when
        val result = parsed(ttRecord())

        // then
        assertSoftly(result) {
            instanceId.keyIdentifier shouldBe 2
            instanceId.shellIterationNumber shouldBe 3
            instanceId.isamId shouldBe "0A0B0C0D"
            instanceId.isamSequenceNumber shouldBe 0x000102
            seal shouldBe "1122334455667788"
        }
    }

    @Test
    fun `parses the amount paid group`() {
        // given cash, currency nibble 0, 250, NoFareCharged, VAT 20 percent
        val amount = hex("1000FA17D0")

        // when
        val result = parsed(ttRecord(bitMap = TT_AMT, groups = amount)).amountPaid!!

        // then
        assertSoftly(result) {
            methodOfPayment shouldBe PaymentMethod.Known.Cash
            this.amount shouldBe Amount(250, Currency.fromNibble(0))
            noFareCharged shouldBe true
            vatSalesTax shouldBe Percentage(2000)
            companionTravelled.shouldBeNull()
            returnTicket.shouldBeNull()
        }
    }

    @Test
    fun `reads the companion and return flags from format revision 2`() {
        // given
        val amount = hex("1000FAC000")

        // when
        val result = parsed(ttRecord(bitMap = TT_AMT, groups = amount, formatRevision = 2)).amountPaid!!

        // then
        assertSoftly(result) {
            companionTravelled shouldBe true
            returnTicket shouldBe true
            noFareCharged shouldBe false
        }
    }

    @Test
    fun `parses groups in bitmap order`() {
        // given
        val groups =
            loc2(203, "1072".toByteArray()) + // destination
                byteArrayOf(0x04) + // IPE pointer
                loc2(202, hex("01020305")) + // origin
                loc2(203, "9813".toByteArray()) + // routing code
                hex("633597") // IIN

        // when
        val result =
            parsed(ttRecord(bitMap = TT_DEST or TT_IPEID or TT_ORGN or TT_RC or TT_IIN, groups = groups))

        // then
        assertSoftly(result) {
            destination!!.locationType shouldBe Loc1Type.SHORT_RAIL_NLC
            destination!!.location shouldBe Loc1Payload.ShortRailNlc("1072")
            ipePointer shouldBe 4
            origin!!.location shouldBe Loc1Payload.BusFareStageType1("010203".hexToByteString(), 5)
            routingCode!!.location shouldBe Loc1Payload.ShortRailNlc("9813")
            iin shouldBe "633597"
        }
    }

    @Test
    fun `keeps the body of a location type without a typed decoding`() {
        // when
        val result = parsed(ttRecord(bitMap = TT_ORGN, groups = loc2(217, hex("AABBCCDDEEFF"))))

        // then
        assertSoftly(result.origin!!) {
            locationTypeCode shouldBe 217
            locationType.shouldBeNull()
            location shouldBe Loc1Payload.RawBytes("AABBCCDDEEFF".hexToByteString())
        }
    }

    @Test
    fun `parses candidate ipes and their flags in format revision 3`() {
        // given pointers 1, 2, 3, 0 and both flags
        val cipe = hex("088603")

        // when
        val result = parsed(ttRecord(bitMap = TT_CIPE, groups = cipe, formatRevision = 3)).candidateIpes!!

        // then
        assertSoftly(result) {
            ipePointers shouldBe listOf(1, 2, 3)
            invalidTravel shouldBe true
            inspected shouldBe true
        }
    }

    @Test
    fun `parses the check in details of format revision 4`() {
        // given
        val groups = hex("0A0B0C0D" + "000102" + "F00000") + hex("1FE001")

        // when
        val result = parsed(ttRecord(bitMap = TT_ENTRY or TT_ENTRY_OID, groups = groups, formatRevision = 4))

        // then
        assertSoftly(result) {
            entry!!.isamId shouldBe "0A0B0C0D"
            entry!!.isamSequenceNumber shouldBe 0x000102
            entry!!.dateTimeStamp shouldBe TT_DTS.decodeDateTime()
            entryOperator!!.oid shouldBe 0x1FE0
            entryOperator!!.iinIndex shouldBe 1
        }
    }

    @Test
    fun `keeps the bytes left in the data group as user defined data`() {
        // when
        val result = parsed(ttRecord(bitMap = TT_USER_DEFINED, groups = hex("DEADBEEF42")))

        // then
        result.userDefined shouldBe "DEADBEEF42".hexToByteString()
    }

    @Test
    fun `returns null for an unused log slot`() {
        ByteString(ByteArray(48)).parseTransientTicketRecord().shouldBeNull()
    }

    @ParameterizedTest
    @ValueSource(ints = [0, 5])
    fun `rejects an unsupported format revision`(formatRevision: Int) {
        unparsed(ttRecord(formatRevision = formatRevision)).reason shouldBe
            TransientTicketRecordFailureReason.UnsupportedFormatRevision
    }

    @ParameterizedTest
    @CsvSource("16, 1", "64, 1", "256, 2", "512, 3", "1024, 3")
    fun `rejects a group the format revision does not define`(
        bit: Int,
        formatRevision: Int,
    ) {
        unparsed(ttRecord(bitMap = bit, groups = ByteArray(12), formatRevision = formatRevision)).reason shouldBe
            TransientTicketRecordFailureReason.MalformedData
    }

    @Test
    fun `rejects a group that overruns the declared length`() {
        unparsed(ttRecord(bitMap = TT_DEST, groups = loc2(203, "1072".toByteArray()), length = 2)).reason shouldBe
            TransientTicketRecordFailureReason.MalformedData
    }

    @Test
    fun `rejects non zero padding`() {
        unparsed(ttRecord(groups = byteArrayOf(1))).reason shouldBe TransientTicketRecordFailureReason.MalformedData
    }

    @Test
    fun `keeps the payload of a truncated record`() {
        // given
        val record = ttRecord().substring(0, 12)

        // when
        val result = unparsed(record)

        // then
        result.payload shouldBe record
    }
}
