package io.github.stuartyboarder.kardworkbench.itso.api

import io.github.stuartyboarder.kardworkbench.itso.internal.DateDecoder.decodeDateTime
import io.kotest.matchers.shouldBe
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Test

class ParsedValueRecordTest {
    @Test
    fun `exposes the fields common to every parsed value record`() {
        // given
        val dateTime = 0x333333.decodeDateTime()
        val records: List<ParsedValueRecord> =
            listOf(
                IpeTyp22ValueRecord(
                    transactionType = TransactionType.Sale,
                    transactionSequenceNumber = 2,
                    dateTimeStamp = dateTime,
                    isamIdModifier = "44444444".hexToByteString(),
                    actionSequenceNumber = 3,
                    numberRemainingPasses = 4,
                    typ22ValueFlags = IpeTyp22ValueFlags(0, autoRenewEnabled = false, storedTicketsEnabled = false),
                    expiryDateSp = ItsoDate.Invalid(0),
                    expiryDateCurrent = ItsoDate.Invalid(0),
                ),
                IpeTyp23ValueRecord(
                    transactionType = TransactionType.StrAutoload,
                    transactionSequenceNumber = 6,
                    dateTimeStamp = dateTime,
                    isamIdModifier = "55555555".hexToByteString(),
                    actionSequenceNumber = 7,
                    countRemainingRidesJourneys = 8,
                    countTransfers = 9,
                    typ23ValueFlags = 10,
                ),
            )

        // then
        records.map { it.transactionType } shouldBe listOf(TransactionType.Sale, TransactionType.StrAutoload)
        records.map { it.transactionSequenceNumber } shouldBe listOf(2, 6)
        records.map { it.dateTimeStamp } shouldBe listOf(dateTime, dateTime)
        records.map { it.isamIdModifier } shouldBe
            listOf("44444444".hexToByteString(), "55555555".hexToByteString())
        records.map { it.actionSequenceNumber } shouldBe listOf(3, 7)
    }
}
