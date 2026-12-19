package io.github.stuartyboarder.kardworkbench.emv.internal

import com.github.devnied.emvnfccard.model.Application
import com.github.devnied.emvnfccard.model.EmvCard
import com.github.devnied.emvnfccard.model.EmvTrack2
import io.github.stuartyboarder.kardworkbench.emv.api.EmvApplicationSummary
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Test
import java.time.ZoneOffset
import java.util.Date

class EmvCardSummaryMapperTest {
    @Test
    fun `maps a card to a summary with a masked PAN`() {
        // given
        val card =
            EmvCard().apply {
                track2 =
                    EmvTrack2().apply {
                        cardNumber = "4111111111111111"
                        expireDate =
                            Date.from(
                                java.time.LocalDate
                                    .of(2029, 12, 31)
                                    .atStartOfDay()
                                    .toInstant(ZoneOffset.UTC),
                            )
                    }
                applications.add(
                    Application().apply {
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
