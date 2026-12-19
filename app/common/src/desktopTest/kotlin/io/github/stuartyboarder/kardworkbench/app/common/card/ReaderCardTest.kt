package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.ReaderState
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ReaderCardTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `disables connect when no reader is selected`() =
        runComposeUiTest {
            // when
            setContent {
                MaterialTheme {
                    readerCard(
                        state = ReaderState(readers = emptyList(), selectedName = ""),
                        enabled = true,
                        send = {},
                    )
                }
            }

            // then
            onNodeWithText("NO READER DETECTED").assertExists()
            onNodeWithText("CONNECT READER").assertIsNotEnabled()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `selecting a reader and mode sends intents`() =
        runComposeUiTest {
            // given
            val intents = mutableListOf<KardReaderIntent>()
            val state = ReaderState(readers = listOf("Reader A", "Reader B"), selectedName = "Reader A")

            setContent {
                MaterialTheme {
                    readerCard(state = state, enabled = true, send = { intents += it })
                }
            }

            // when
            onNode(hasText("Reader A") and hasClickAction()).performClick()
            onNode(hasText("Reader B") and hasClickAction()).performClick()
            onNodeWithText("REAL").performClick()
            onNodeWithText("CONNECT READER").assertIsEnabled().performClick()

            // then
            intents shouldBe
                listOf(
                    KardReaderIntent.SelectReader("Reader B"),
                    KardReaderIntent.SetReaderMode(ReaderMode.REAL),
                    KardReaderIntent.Connect,
                )
        }
}
