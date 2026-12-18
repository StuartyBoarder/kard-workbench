package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.app.common.successfulItsoRead
import io.github.stuartyboarder.kardworkbench.emv.api.EmvApplicationSummary
import io.github.stuartyboarder.kardworkbench.emv.api.EmvCardSummary
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Test

class CardDetailsCardTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `disables details when no card result is present`() =
        runComposeUiTest {
            // when
            setContent {
                MaterialTheme {
                    cardDetailsCard()
                }
            }

            // then
            onNodeWithText("Details").assertIsNotEnabled()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `renders itso shell details and opens the details dialog`() =
        runComposeUiTest {
            // given
            val result = successfulItsoRead()

            // when
            setContent {
                MaterialTheme {
                    cardDetailsCard(itsoShellResult = result)
                }
            }

            // then
            onNodeWithText("633597000100000014").assertIsDisplayed()
            onNodeWithText("Generic micro-processor").assertIsDisplayed()
            onNodeWithText("2018-11-21 (1F3A)").assertIsDisplayed()
            onNodeWithText("No IPEs").assertIsDisplayed()
            onNodeWithText("Details").assertIsEnabled().performClick()
            onNodeWithText("ITSO Shell").assertIsDisplayed()
            onNodeWithText("Close").performClick()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `renders emv card details and opens the details dialog`() =
        runComposeUiTest {
            // given
            val result = emvResult()

            // when
            setContent {
                MaterialTheme {
                    cardDetailsCard(emvCardResult = result)
                }
            }

            // then
            onNodeWithText("411111******1111").assertIsDisplayed()
            onNodeWithText("VISA DEBIT").assertIsDisplayed()
            onNodeWithText("Details").assertIsEnabled().performClick()
            onNodeWithText("EMV Card").assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows itso details when both card results are present`() =
        runComposeUiTest {
            // given
            val itso = successfulItsoRead()
            val emv = emvResult()

            // when
            setContent {
                MaterialTheme {
                    cardDetailsCard(itsoShellResult = itso, emvCardResult = emv)
                }
            }

            // then
            onNodeWithText("633597000100000014").assertIsDisplayed()
            onNodeWithText("411111******1111").assertDoesNotExist()
        }

    private fun emvResult() =
        ReadEmvCardResult.Success(
            EmvCardSummary(
                maskedPan = "411111******1111",
                type = "VISA",
                expiryDate = LocalDate(2029, 12, 31),
                applications = listOf(EmvApplicationSummary("VISA DEBIT", "A0000000031010")),
                readTimeMs = 12,
            ),
        )
}
