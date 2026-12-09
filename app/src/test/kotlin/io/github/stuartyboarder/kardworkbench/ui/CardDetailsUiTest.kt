package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.emv.api.EmvApplicationSummary
import io.github.stuartyboarder.kardworkbench.emv.api.EmvCardSummary
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.ui.card.cardDetailsCard
import io.kotest.matchers.booleans.shouldBeTrue
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Test

class CardDetailsUiTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `renders the isrn from the core result`() =
        runComposeUiTest {
            val state = KardReaderUiState(itsoShellResult = successfulItsoRead())

            setContent { MaterialTheme { cardDetailsCard(state.itsoShellResult) } }

            onNodeWithText(ISRN).assertIsDisplayed()
            onNodeWithText("Generic micro-processor").assertIsDisplayed()
            onNodeWithText("2018-11-21 (1F3A)").assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `wraps the shell expiry at a narrow width without dropping raw bits`() =
        runComposeUiTest {
            val state = KardReaderUiState(itsoShellResult = successfulItsoRead())

            setContent {
                MaterialTheme {
                    Row {
                        Box(Modifier.width(180.dp)) { cardDetailsCard(state.itsoShellResult) }
                        Box(Modifier.width(400.dp)) { cardDetailsCard(state.itsoShellResult) }
                    }
                }
            }

            val values = onAllNodesWithText("2018-11-21 (1F3A)")
            val narrow = values[0].getBoundsInRoot()
            val wide = values[1].getBoundsInRoot()
            (
                (narrow.bottom.value - narrow.top.value) >
                    (wide.bottom.value - wide.top.value) * 1.5f
            ).shouldBeTrue()
            values[0].assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `disables the details button until a card is read`() =
        runComposeUiTest {
            setContent { MaterialTheme { cardDetailsCard(null) } }

            onNodeWithText("Details").assertIsNotEnabled()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `enables the details button once a card is read`() =
        runComposeUiTest {
            val state = KardReaderUiState(itsoShellResult = successfulItsoRead())

            setContent { MaterialTheme { cardDetailsCard(state.itsoShellResult) } }

            onNodeWithText("Details").assertIsEnabled()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows a placeholder when the core result has no ipe entries`() =
        runComposeUiTest {
            val state = KardReaderUiState(itsoShellResult = successfulItsoRead())

            setContent { MaterialTheme { cardDetailsCard(state.itsoShellResult) } }

            onNodeWithText("No IPE entries").assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `renders the masked pan for an emv card`() =
        runComposeUiTest {
            val result =
                ReadEmvCardResult.Success(
                    EmvCardSummary(
                        maskedPan = "411111******1111",
                        type = "VISA",
                        expiryDate = LocalDate(2029, 12, 31),
                        applications = listOf(EmvApplicationSummary("VISA DEBIT", "A0000000031010")),
                        readTimeMs = 12,
                    ),
                )

            setContent { MaterialTheme { cardDetailsCard(emvCardResult = result) } }

            onNodeWithText("411111******1111").assertIsDisplayed()
            onNodeWithText("VISA DEBIT").assertIsDisplayed()
            onNodeWithText("Details").assertIsEnabled()
        }

    private companion object {
        const val ISRN = "633597000100000014"
    }
}
