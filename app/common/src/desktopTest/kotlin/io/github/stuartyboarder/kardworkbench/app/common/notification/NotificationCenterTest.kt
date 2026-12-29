package io.github.stuartyboarder.kardworkbench.app.common.notification

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.MessageId
import io.github.stuartyboarder.kardworkbench.app.common.MessageSeverity
import io.github.stuartyboarder.kardworkbench.app.common.UiText
import io.github.stuartyboarder.kardworkbench.app.common.UserMessage
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class NotificationCenterTest {
    @Test
    fun `shows the latest message and dismisses it`() =
        runComposeUiTest {
            // given
            val intents = mutableListOf<KardReaderIntent>()
            val messages =
                listOf(
                    UserMessage(MessageId.SELECT_FILE, MessageSeverity.WARNING, UiText.Literal("first")),
                    UserMessage(MessageId.SEND_APDU, MessageSeverity.ERROR, UiText.Literal("second")),
                )

            setContent {
                MaterialTheme {
                    NotificationCenter(
                        messages = messages,
                        selectedSeverity = null,
                        send = { intents += it },
                        autoHideMillis = 0,
                    )
                }
            }

            // then
            onNodeWithText("second").assertIsDisplayed()

            // when
            onNodeWithText("DISMISS").performClick()

            // then
            intents shouldBe listOf(KardReaderIntent.DismissMessage(1))
        }

    @Test
    fun `filters messages by selected severity`() =
        runComposeUiTest {
            // given
            val messages =
                listOf(
                    UserMessage(MessageId.SELECT_FILE, MessageSeverity.WARNING, UiText.Literal("warn")),
                    UserMessage(MessageId.SEND_APDU, MessageSeverity.ERROR, UiText.Literal("err")),
                )

            // when
            setContent {
                MaterialTheme {
                    NotificationCenter(
                        messages = messages,
                        selectedSeverity = MessageSeverity.WARNING,
                        send = {},
                        autoHideMillis = 0,
                    )
                }
            }

            // then
            onNodeWithText("warn").assertIsDisplayed()
            onNodeWithText("err").assertDoesNotExist()
        }

    @Test
    fun `shows every message and dismisses them all`() =
        runComposeUiTest {
            // given
            val intents = mutableListOf<KardReaderIntent>()
            val messages =
                listOf(
                    UserMessage(MessageId.SELECT_FILE, MessageSeverity.WARNING, UiText.Literal("warn")),
                    UserMessage(MessageId.SEND_APDU, MessageSeverity.ERROR, UiText.Literal("err")),
                )

            setContent {
                MaterialTheme {
                    NotificationCenter(
                        messages = messages,
                        selectedSeverity = null,
                        send = { intents += it },
                        autoHideMillis = 0,
                        showAll = true,
                    )
                }
            }

            // then
            onNodeWithText("warn").assertIsDisplayed()
            onNodeWithText("err").assertIsDisplayed()

            // when
            onNodeWithText("Dismiss All").performClick()

            // then
            intents shouldBe listOf(KardReaderIntent.DismissAllMessages)
        }
}
