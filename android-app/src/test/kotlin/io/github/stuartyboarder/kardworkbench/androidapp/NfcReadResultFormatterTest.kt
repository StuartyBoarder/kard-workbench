package io.github.stuartyboarder.kardworkbench.androidapp

import io.github.stuartyboarder.kardworkbench.emv.api.EmvApplicationSummary
import io.github.stuartyboarder.kardworkbench.emv.api.EmvCardSummary
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Test

class NfcReadResultFormatterTest {
    @Test
    fun `formats a successful card read`() {
        val result =
            ReadEmvCardResult.Success(
                EmvCardSummary(
                    maskedPan = "123456******3456",
                    type = "VISA",
                    expiryDate = LocalDate(2030, 12, 31),
                    applications =
                        listOf(
                            EmvApplicationSummary(label = "VISA CREDIT", aid = "A0000000031010"),
                        ),
                    readTimeMs = 120,
                ),
            )

        formatNfcReadResult(result) shouldBe
            "PAN: 123456******3456\nType: VISA\nExpiry: 2030-12-31\nApp: VISA CREDIT (A0000000031010)"
    }

    @Test
    fun `formats a missing card`() {
        formatNfcReadResult(ReadEmvCardResult.NotConnected) shouldBe "No card connected."
    }

    @Test
    fun `formats a read failure`() {
        formatNfcReadResult(ReadEmvCardResult.Failure("boom")) shouldBe "Read failed: boom"
    }
}
