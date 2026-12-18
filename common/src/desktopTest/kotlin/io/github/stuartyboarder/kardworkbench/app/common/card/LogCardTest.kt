package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class LogCardTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows empty state when there are no log lines`() =
        runComposeUiTest {
            // when
            setContent {
                MaterialTheme {
                    logCard(logMessages = emptyList(), send = {})
                }
            }

            // then
            onNodeWithText("Log output will appear here").assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows log lines`() =
        runComposeUiTest {
            // given
            val messages = listOf("APDU: 00 A4", "WARN: something odd")

            // when
            setContent {
                MaterialTheme {
                    logCard(logMessages = messages, send = {})
                }
            }

            // then
            onNodeWithText("APDU: 00 A4").assertIsDisplayed()
            onNodeWithText("WARN: something odd").assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `filters log lines by the filter text`() =
        runComposeUiTest {
            // given
            val messages = listOf("APDU: 00 A4", "WARN: something odd")
            setContent {
                MaterialTheme {
                    logCard(logMessages = messages, send = {})
                }
            }

            // when
            onNodeWithText("").performTextInput("warn")

            // then
            onNodeWithText("WARN: something odd").assertIsDisplayed()
            onNodeWithText("APDU: 00 A4").assertDoesNotExist()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows no-match state when filter excludes all lines`() =
        runComposeUiTest {
            // given
            val messages = listOf("APDU: 00 A4")
            setContent {
                MaterialTheme {
                    logCard(logMessages = messages, send = {})
                }
            }

            // when
            onNodeWithText("").performTextInput("missing")

            // then
            onNodeWithText("No matching log entries").assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `clear sends the clear log intent`() =
        runComposeUiTest {
            // given
            val intents = mutableListOf<KardReaderIntent>()

            setContent {
                MaterialTheme {
                    logCard(logMessages = listOf("hello"), send = { intents += it })
                }
            }

            // when
            onNodeWithText("CLEAR").performClick()

            // then
            intents shouldBe listOf(KardReaderIntent.ClearLog)
        }
}
