package io.github.stuartyboarder.kardworkbench.emv.internal

import com.github.devnied.emvnfccard.model.EmvApplication
import com.github.devnied.emvnfccard.model.EmvCard
import io.github.stuartyboarder.kardworkbench.emv.api.EmvApplicationSummary
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.ZoneOffset
import java.util.Date

class EmvCardSummaryMapperTest {
    @ParameterizedTest
    @CsvSource(
        "4111111111111111, 411111******1111",
        "378282246310005, 378282*****0005",
        "5555 5555 5555 4444, 555555******4444",
        "123456789, *********",
    )
    fun `keeps only the first six and last four digits of a PAN`(
        pan: String,
        expected: String,
    ) {
        // expect
        maskPan(pan) shouldBe expected
    }

    @Test
    fun `has no masked PAN when there is no PAN`() {
        // expect
        maskPan(null).shouldBeNull()
        maskPan("").shouldBeNull()
    }

    @Test
    fun `maps a card to a summary with a masked PAN`() {
        // given
        val card =
            EmvCard().apply {
                cardNumber = "4111111111111111"
                expireDate =
                    Date.from(
                        java.time.LocalDate
                            .of(2029, 12, 31)
                            .atStartOfDay()
                            .toInstant(ZoneOffset.UTC),
                    )
                applications =
                    listOf(
                        EmvApplication().apply {
                            applicationLabel = "VISA DEBIT"
                            aid = byteArrayOf(0xA0.toByte(), 0x00, 0x00, 0x00, 0x03, 0x10, 0x10)
                        },
                    )
            }

        // when
        val summary = card.toSummary(readTimeMs = 42)

        // then
        summary.maskedPan shouldBe "411111******1111"
        summary.expiryDate shouldBe LocalDate(2029, 12, 31)
        summary.applications shouldBe listOf(EmvApplicationSummary("VISA DEBIT", "A0000000031010"))
        summary.readTimeMs shouldBe 42
        summary.toString().contains("4111111111111111") shouldBe false
    }
}
