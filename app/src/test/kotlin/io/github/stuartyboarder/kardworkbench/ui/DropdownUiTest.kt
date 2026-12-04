package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.material.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.ui.card.apduCard
import io.github.stuartyboarder.kardworkbench.ui.card.readerCard
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class DropdownUiTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `selecting a reader sends the select reader intent`() =
        runComposeUiTest {
            val intents = mutableListOf<KardReaderIntent>()
            val state = ReaderState(readers = listOf("Reader A", "Reader B"), selectedName = "Reader A")

            setContent {
                MaterialTheme {
                    readerCard(state, enabled = true, send = { intents += it })
                }
            }

            onNode(hasText("Reader A") and hasClickAction()).performClick()
            onNode(hasText("Reader B") and hasClickAction()).performClick()

            intents shouldBe listOf(KardReaderIntent.SelectReader("Reader B"))
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `selecting a reader mode sends the set reader mode intent`() =
        runComposeUiTest {
            val intents = mutableListOf<KardReaderIntent>()

            setContent {
                MaterialTheme {
                    readerCard(ReaderState(), enabled = true, send = { intents += it })
                }
            }

            onNodeWithText("REAL").performClick()

            intents shouldBe listOf(KardReaderIntent.SetReaderMode(ReaderMode.REAL))
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `selecting a stored apdu sends the apply intent`() =
        runComposeUiTest {
            val intents = mutableListOf<KardReaderIntent>()
            val state = ApduState(storedApduNames = listOf("SELECT MF"))

            setContent {
                MaterialTheme {
                    apduCard(state, enabled = true, send = { intents += it })
                }
            }

            onNodeWithText("STORED").performClick()
            onNodeWithText("SELECT MF").performClick()

            intents shouldBe listOf(KardReaderIntent.ApplyStoredApdu("SELECT MF"))
        }
}
