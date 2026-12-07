package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.ui.notification.notificationCenter
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class NotificationCenterTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `renders error and warning notifications with their severity`() =
        runComposeUiTest {
            val messages =
                listOf(
                    UserMessage(MessageId.SELECT_FILE, MessageSeverity.ERROR, "The file was not found"),
                    UserMessage(MessageId.CONNECT_READER, MessageSeverity.WARNING, "No card was detected"),
                )

            setContent {
                MaterialTheme {
                    Box(Modifier.fillMaxSize()) {
                        notificationCenter(messages = messages, send = {})
                    }
                }
            }

            onNodeWithText("Error").assertIsDisplayed()
            onNodeWithText("Warning").assertIsDisplayed()
            onNodeWithText("The file was not found").assertIsDisplayed()
            onNodeWithText("No card was detected").assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `dismissing a notification sends the dismiss intent`() =
        runComposeUiTest {
            val intents = mutableListOf<KardReaderIntent>()
            val messages =
                listOf(UserMessage(MessageId.SELECT_FILE, MessageSeverity.ERROR, "The file was not found"))

            setContent {
                MaterialTheme {
                    Box(Modifier.fillMaxSize()) {
                        notificationCenter(messages = messages, send = { intents += it })
                    }
                }
            }

            onNodeWithTag("notification-dismiss-SELECT_FILE").performClick()

            intents shouldBe listOf(KardReaderIntent.DismissMessage(MessageId.SELECT_FILE))
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `renders nothing when there are no notifications`() =
        runComposeUiTest {
            setContent {
                MaterialTheme {
                    Box(Modifier.fillMaxSize()) {
                        notificationCenter(messages = emptyList(), send = {})
                    }
                }
            }

            onNodeWithTag("notification-center").assertDoesNotExist()
        }
}
