package io.github.stuartyboarder.kardworkbench.itso.api

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Test

class IpeTyp23ValueRecordsTest {
    @Test
    fun `orders a single value record data group newest first`() {
        // given
        val ipe = ipeTyp23Fixture(listOf(parsed(record(2), record(5), record(1))))

        // when
        val result = ipe.valueRecords

        // then
        result.map { it.transactionSequenceNumber } shouldContainExactly listOf(5, 2, 1)
    }

    @Test
    fun `merges both value record data groups newest first`() {
        // given
        val current = parsed(record(6), record(4), record(2))
        val previous = parsed(record(7), record(5), record(3))
        val ipe = ipeTyp23Fixture(listOf(current, previous))

        // when
        val result = ipe.valueRecords

        // then
        result.map { it.transactionSequenceNumber } shouldContainExactly listOf(7, 6, 5, 4, 3, 2)
    }

    @Test
    fun `orders records when several share a date and time stamp`() {
        // given
        val ipe = ipeTyp23Fixture(listOf(parsed(record(2, 0), record(5, 0), record(1, 0))))

        // when
        val result = ipe.valueRecords

        // then
        result.map { it.transactionSequenceNumber } shouldContainExactly listOf(5, 2, 1)
    }

    @Test
    fun `keeps the group and dataset order when transaction sequence numbers are duplicated`() {
        // given
        val ipe =
            ipeTyp23Fixture(
                listOf(
                    parsed(record(0, dateTimeStamp = 0), record(0, dateTimeStamp = 10)),
                    parsed(record(0, dateTimeStamp = 20)),
                ),
            )

        // when
        val result = ipe.valueRecords

        // then
        result.map { it.dateTimeStamp.rawBits } shouldContainExactly listOf(0, 10, 20)
    }

    @Test
    fun `orders records across the transaction sequence number rollover`() {
        // given
        val ipe = ipeTyp23Fixture(listOf(parsed(record(0xFFE), record(0xFFF), record(0x000, dateTimeStamp = 0x1000))))

        // when
        val result = ipe.valueRecords

        // then
        result.map { it.transactionSequenceNumber } shouldContainExactly listOf(0x000, 0xFFF, 0xFFE)
    }

    @Test
    fun `returns an empty list when there is no value record data group`() {
        // expect
        ipeTyp23Fixture(null).valueRecords.shouldBeEmpty()
    }

    @Test
    fun `returns an empty list when every value record data group is unparsed`() {
        // given
        val ipe =
            ipeTyp23Fixture(
                listOf(
                    ValueRecordDataGroup.Unparsed(
                        payload = ByteString(0xAA.toByte()),
                        reason = ValueRecordParseFailureReason.MalformedData,
                    ),
                ),
            )

        // expect
        ipe.valueRecords.shouldBeEmpty()
    }

    @Test
    fun `returns an empty list when the parsed value record data groups are empty`() {
        // given
        val ipe = ipeTyp23Fixture(listOf(parsed()))

        // expect
        ipe.valueRecords.shouldBeEmpty()
    }

    private fun record(
        transactionSequenceNumber: Int,
        dateTimeStamp: Int = transactionSequenceNumber,
    ) = IpeTyp23ValueRecord(
        transactionType = TransactionType.NotSpecified,
        transactionSequenceNumber = transactionSequenceNumber,
        dateTimeStamp =
            ItsoDateTime.Valid(
                value =
                    DTS_EPOCH
                        .toInstant(TimeZone.UTC)
                        .plus(dateTimeStamp, DateTimeUnit.MINUTE)
                        .toLocalDateTime(TimeZone.UTC),
                rawBits = dateTimeStamp,
            ),
        isamIdModifier = ByteString(0, 0, 0, 0),
        actionSequenceNumber = 0,
        countRemainingRidesJourneys = 0,
        countTransfers = 0,
        typ23ValueFlags = 0,
    )

    private fun parsed(vararg records: IpeTyp23ValueRecord) =
        ValueRecordDataGroup.Parsed(
            header = ValueGroupHeader(length = 1, bitMap = 0, formatRevision = 9),
            valueRecords = records.toList(),
        )

    private companion object {
        private val DTS_EPOCH = LocalDateTime(2028, 11, 24, 20, 16)
    }
}
