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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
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
    fun `spaces the isrn fvc and shell expiry rows vertically`() =
        runComposeUiTest {
            val state = KardReaderUiState(itsoShellResult = successfulItsoRead())

            setContent { MaterialTheme { cardDetailsCard(state.itsoShellResult) } }

            val isrnBottom = onNodeWithTag("detail-row-ISRN").getBoundsInRoot().bottom.value
            val fvcBounds = onNodeWithTag("detail-row-FVC").getBoundsInRoot()
            val expBounds = onNodeWithTag("detail-row-Shell EXP").getBoundsInRoot()
            (fvcBounds.top.value - isrnBottom >= 4f).shouldBeTrue()
            (expBounds.top.value - fvcBounds.bottom.value >= 4f).shouldBeTrue()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `renders ipe directory entries as stacked detail rows`() =
        runComposeUiTest {
            val state =
                KardReaderUiState(
                    itsoShellResult =
                        successfulItsoRead(
                            entries =
                                listOf(
                                    ipe(
                                        0x123,
                                        2,
                                        5,
                                        ItsoDate.Valid(date = LocalDate(2018, 11, 21), rawBits = 0x1F3A),
                                    ),
                                    ipe(
                                        0x456,
                                        3,
                                        7,
                                        ItsoDate.Valid(date = LocalDate(2027, 5, 8), rawBits = 0x2B4C),
                                    ),
                                ),
                        ),
                )

            setContent { MaterialTheme { cardDetailsCard(state.itsoShellResult) } }

            onNodeWithText("IPE 1").assertIsDisplayed()
            onNodeWithText("OID 291 · Travel rights · PTYP 5 · EXP 2018-11-21 (1F3A)")
                .assertIsDisplayed()
            onNodeWithText("IPE 2").assertIsDisplayed()
            onNodeWithText("OID 1110 · Loyalty 1 · PTYP 7 · EXP 2027-05-08 (2B4C)")
                .assertIsDisplayed()

            val firstTop = onNodeWithText("IPE 1").getBoundsInRoot().top.value
            val secondTop = onNodeWithText("IPE 2").getBoundsInRoot().top.value
            (firstTop < secondTop).shouldBeTrue()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `wraps a long ipe label instead of clipping it at a narrow width`() =
        runComposeUiTest {
            val longLabel = "OID 291 · Travel rights · PTYP 5 · EXP 2018-11-21 (1F3A)"
            val state =
                KardReaderUiState(
                    itsoShellResult =
                        successfulItsoRead(
                            entries =
                                listOf(
                                    ipe(
                                        0x123,
                                        2,
                                        5,
                                        ItsoDate.Valid(date = LocalDate(2018, 11, 21), rawBits = 0x1F3A),
                                    ),
                                ),
                        ),
                )

            setContent { MaterialTheme { Box(Modifier.width(240.dp)) { cardDetailsCard(state.itsoShellResult) } } }

            val longValue = onNodeWithText(longLabel)
            val shortValue = onNodeWithText("2018-11-21 (1F3A)")
            val rowBounds = onNodeWithTag("detail-row-IPE 1").getBoundsInRoot()
            val longBounds = longValue.getBoundsInRoot()
            val shortBounds = shortValue.getBoundsInRoot()
            (
                (longBounds.bottom.value - longBounds.top.value) >
                    (shortBounds.bottom.value - shortBounds.top.value) * 1.5f
            ).shouldBeTrue()
            (longValue.getBoundsInRoot().right.value <= rowBounds.right.value).shouldBeTrue()
            longValue.assertIsDisplayed()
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
    fun `shows a placeholder until a card is read`() =
        runComposeUiTest {
            setContent { MaterialTheme { cardDetailsCard(null) } }

            onNodeWithText("No ITSO card read yet").assertIsDisplayed()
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

    private companion object {
        const val ISRN = "633597000100000014"
    }
}
