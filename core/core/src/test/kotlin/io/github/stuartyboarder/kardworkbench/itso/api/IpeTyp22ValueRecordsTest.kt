package io.github.stuartyboarder.kardworkbench.itso.api

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Test

class IpeTyp22ValueRecordsTest {
    @Test
    fun `merges both value record data groups newest first`() {
        // given
        val current = parsed(record(6), record(4), record(2))
        val previous = parsed(record(7), record(5), record(3))
        val ipe = ipeTyp22Fixture(listOf(current, previous))

        // when
        val result = ipe.valueRecords

        // then
        result.map { it.transactionSequenceNumber } shouldContainExactly listOf(7, 6, 5, 4, 3, 2)
    }

    @Test
    fun `orders records across the transaction sequence number rollover`() {
        // given
        val ipe = ipeTyp22Fixture(listOf(parsed(record(0xFFE), record(0xFFF), record(0x000))))

        // when
        val result = ipe.valueRecords

        // then
        result.map { it.transactionSequenceNumber } shouldContainExactly listOf(0x000, 0xFFF, 0xFFE)
    }

    @Test
    fun `returns an empty list when there is no value record data group`() {
        // expect
        ipeTyp22Fixture(null).valueRecords.shouldBeEmpty()
    }

    private fun record(transactionSequenceNumber: Int) =
        IpeTyp22ValueRecord(
            transactionType = TransactionType.NotSpecified,
            transactionSequenceNumber = transactionSequenceNumber,
            dateTimeStamp = ItsoDateTime.Invalid(0),
            isamIdModifier = ByteString(0, 0, 0, 0),
            actionSequenceNumber = 0,
            numberRemainingPasses = 0,
            typ22ValueFlags = IpeTyp22ValueFlags(0, autoRenewEnabled = false, storedTicketsEnabled = false),
            expiryDateSp = ItsoDate.Invalid(0),
            expiryDateCurrent = ItsoDate.Invalid(0),
        )

    private fun parsed(vararg records: IpeTyp22ValueRecord) =
        ValueRecordDataGroup.Parsed(
            header = ValueGroupHeader(length = 1, bitMap = 0, formatRevision = 9),
            valueRecords = records.toList(),
        )
}
