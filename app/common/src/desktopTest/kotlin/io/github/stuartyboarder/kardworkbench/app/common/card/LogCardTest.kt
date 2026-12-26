package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.NativeClipboard
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable

class LogCardTest {
    @Test
    fun `shows empty state when there are no log lines`() =
        runComposeUiTest {
            // when
            setContent {
                MaterialTheme {
                    LogCard(logMessages = emptyList(), send = {})
                }
            }

            // then
            onNodeWithText("Log output will appear here").assertIsDisplayed()
        }

    @Test
    fun `shows log lines`() =
        runComposeUiTest {
            // given
            val messages = listOf("APDU: 00 A4", "WARN: something odd")

            // when
            setContent {
                MaterialTheme {
                    LogCard(logMessages = messages, send = {})
                }
            }

            // then
            onNodeWithText("APDU: 00 A4").assertIsDisplayed()
            onNodeWithText("WARN: something odd").assertIsDisplayed()
        }

    @Test
    fun `filters log lines by the filter text`() =
        runComposeUiTest {
            // given
            val messages = listOf("APDU: 00 A4", "WARN: something odd")
            setContent {
                MaterialTheme {
                    LogCard(logMessages = messages, send = {})
                }
            }

            // when
            onNodeWithText("").performTextInput("warn")

            // then
            onNodeWithText("WARN: something odd").assertIsDisplayed()
            onNodeWithText("APDU: 00 A4").assertDoesNotExist()
        }

    @Test
    fun `shows no-match state when filter excludes all lines`() =
        runComposeUiTest {
            // given
            val messages = listOf("APDU: 00 A4")
            setContent {
                MaterialTheme {
                    LogCard(logMessages = messages, send = {})
                }
            }

            // when
            onNodeWithText("").performTextInput("missing")

            // then
            onNodeWithText("No matching log entries").assertIsDisplayed()
        }

    @Test
    fun `clear sends the clear log intent`() =
        runComposeUiTest {
            // given
            val intents = mutableListOf<KardReaderIntent>()

            setContent {
                MaterialTheme {
                    LogCard(logMessages = listOf("hello"), send = { intents += it })
                }
            }

            // when
            onNodeWithText("CLEAR").performClick()

            // then
            intents shouldBe listOf(KardReaderIntent.ClearLog)
        }

    @OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
    @Test
    fun `selected log lines can be copied without the line markers`() =
        runComposeUiTest {
            // given
            val clipboard = RecordingClipboard()
            setContent {
                CompositionLocalProvider(LocalClipboard provides clipboard) {
                    MaterialTheme {
                        LogCard(logMessages = listOf("first line", "second line"), send = {})
                    }
                }
            }
            val start = onNodeWithText("first line").fetchSemanticsNode().boundsInRoot
            val end = onNodeWithText("second line").fetchSemanticsNode().boundsInRoot

            // when
            onNodeWithText("first line").performMouseInput {
                moveTo(Offset(0f, height / 2f))
                press()
                moveTo(Offset(end.right - start.left, end.center.y - start.top))
                release()
            }
            val copyKey = if (System.getProperty("os.name").startsWith("Mac")) Key.MetaLeft else Key.CtrlLeft
            onNodeWithText("first line").performKeyInput { withKeyDown(copyKey) { pressKey(Key.C) } }
            waitForIdle()

            // then
            val copied = clipboard.entry?.nativeClipEntry as Transferable
            copied.getTransferData(DataFlavor.stringFlavor) shouldBe "first line\nsecond line"
        }
}

private class RecordingClipboard : Clipboard {
    var entry: ClipEntry? = null

    override suspend fun getClipEntry(): ClipEntry? = entry

    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        entry = clipEntry
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override val nativeClipboard: NativeClipboard
        get() = error("Not used by this test")
}
