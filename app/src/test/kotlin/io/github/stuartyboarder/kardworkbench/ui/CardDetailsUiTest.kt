package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.material.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.kotest.matchers.booleans.shouldBeTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class CardDetailsUiTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `renders the isrn from the core result`() =
        runComposeUiTest {
            val state = KardReaderUiState(itsoShellResult = successfulItsoRead())

            setContent { MaterialTheme { cardDetailsCard(state) } }

            onNodeWithText(ISRN).assertIsDisplayed()
            onNodeWithText("Generic micro-processor").assertIsDisplayed()
            onNodeWithText("2018-11-21 (1F3A)").assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `spaces the isrn fvc and shell expiry rows vertically`() =
        runComposeUiTest {
            val state = KardReaderUiState(itsoShellResult = successfulItsoRead())

            setContent { MaterialTheme { cardDetailsCard(state) } }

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
                                        ItsoDate.Valid(date = LocalDate.of(2018, 11, 21), rawBits = 0x1F3A),
                                    ),
                                    ipe(
                                        0x456,
                                        3,
                                        7,
                                        ItsoDate.Valid(date = LocalDate.of(2027, 5, 8), rawBits = 0x2B4C),
                                    ),
                                ),
                        ),
                )

            setContent { MaterialTheme { cardDetailsCard(state) } }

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
    fun `shows a placeholder until a card is read`() =
        runComposeUiTest {
            setContent { MaterialTheme { cardDetailsCard(KardReaderUiState()) } }

            onNodeWithText("No ITSO card read yet").assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows a placeholder when the core result has no ipe entries`() =
        runComposeUiTest {
            val state = KardReaderUiState(itsoShellResult = successfulItsoRead())

            setContent { MaterialTheme { cardDetailsCard(state) } }

            onNodeWithText("No IPE entries").assertIsDisplayed()
        }

    private companion object {
        const val ISRN = "633597000100000014"
    }
}
