package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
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
    fun `shows only the latest notification automatically`() =
        runComposeUiTest {
            val messages =
                listOf(
                    UserMessage(MessageId.SELECT_FILE, MessageSeverity.ERROR, "The file was not found"),
                    UserMessage(MessageId.CONNECT_READER, MessageSeverity.WARNING, "No card was detected"),
                )

            setContent {
                MaterialTheme {
                    Box(Modifier.fillMaxSize()) {
                        notificationCenter(messages = messages, selectedSeverity = null, send = {})
                    }
                }
            }

            onNodeWithText("No card was detected").assertIsDisplayed()
            onAllNodesWithText("The file was not found").assertCountEquals(0)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows every message for the selected severity`() =
        runComposeUiTest {
            val messages =
                listOf(
                    UserMessage(MessageId.SELECT_FILE, MessageSeverity.ERROR, "The file was not found"),
                    UserMessage(MessageId.CONNECT_READER, MessageSeverity.WARNING, "No card was detected"),
                    UserMessage(MessageId.READ_RECORD, MessageSeverity.ERROR, "The record could not be read"),
                )

            setContent {
                MaterialTheme {
                    Box(Modifier.fillMaxSize()) {
                        notificationCenter(
                            messages = messages,
                            selectedSeverity = MessageSeverity.ERROR,
                            send = {},
                        )
                    }
                }
            }

            onNodeWithText("The file was not found").assertIsDisplayed()
            onNodeWithText("The record could not be read").assertIsDisplayed()
            onAllNodesWithText("No card was detected").assertCountEquals(0)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `hides the latest notification after the auto-hide delay`() =
        runComposeUiTest {
            val messages =
                listOf(UserMessage(MessageId.CONNECT_READER, MessageSeverity.WARNING, "No card was detected"))

            setContent {
                MaterialTheme {
                    Box(Modifier.fillMaxSize()) {
                        notificationCenter(
                            messages = messages,
                            selectedSeverity = null,
                            send = {},
                            autoHideMillis = 100,
                        )
                    }
                }
            }

            onNodeWithText("No card was detected").assertIsDisplayed()

            waitUntil(timeoutMillis = 2_000) {
                onAllNodesWithText("No card was detected").fetchSemanticsNodes().isEmpty()
            }

            onAllNodesWithText("No card was detected").assertCountEquals(0)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows the latest notification again when a new message arrives`() =
        runComposeUiTest {
            var messages by
                mutableStateOf(
                    listOf(UserMessage(MessageId.CONNECT_READER, MessageSeverity.WARNING, "No card was detected")),
                )

            setContent {
                MaterialTheme {
                    Box(Modifier.fillMaxSize()) {
                        notificationCenter(
                            messages = messages,
                            selectedSeverity = null,
                            send = {},
                            autoHideMillis = 100,
                        )
                    }
                }
            }

            waitUntil(timeoutMillis = 2_000) {
                onAllNodesWithText("No card was detected").fetchSemanticsNodes().isEmpty()
            }

            messages =
                messages + UserMessage(MessageId.SELECT_FILE, MessageSeverity.ERROR, "The file was not found")

            onNodeWithText("The file was not found").assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows the latest notification again when an identical message arrives`() =
        runComposeUiTest {
            val warning = UserMessage(MessageId.CONNECT_READER, MessageSeverity.WARNING, "No card was detected")
            var messages by mutableStateOf(listOf(warning))

            setContent {
                MaterialTheme {
                    Box(Modifier.fillMaxSize()) {
                        notificationCenter(
                            messages = messages,
                            selectedSeverity = null,
                            send = {},
                            autoHideMillis = 100,
                        )
                    }
                }
            }

            waitUntil(timeoutMillis = 2_000) {
                onAllNodesWithText("No card was detected").fetchSemanticsNodes().isEmpty()
            }

            messages = messages + warning

            onNodeWithText("No card was detected").assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `reports a new notification when a message is added`() =
        runComposeUiTest {
            var newNotifications = 0
            val first = UserMessage(MessageId.SELECT_FILE, MessageSeverity.ERROR, "The file was not found")
            var messages by mutableStateOf(listOf(first))

            setContent {
                MaterialTheme {
                    Box(Modifier.fillMaxSize()) {
                        notificationCenter(
                            messages = messages,
                            selectedSeverity = MessageSeverity.ERROR,
                            send = {},
                            autoHideMillis = 0,
                            onNewNotification = { newNotifications++ },
                        )
                    }
                }
            }

            waitForIdle()
            val initialNotifications = newNotifications

            messages =
                messages +
                UserMessage(MessageId.CONNECT_READER, MessageSeverity.WARNING, "No card was detected")

            waitForIdle()

            newNotifications shouldBe initialNotifications + 1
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
                        notificationCenter(
                            messages = messages,
                            selectedSeverity = null,
                            send = { intents += it },
                        )
                    }
                }
            }

            onNodeWithTag("notification-dismiss-SELECT_FILE").performClick()

            intents shouldBe listOf(KardReaderIntent.DismissMessage(messages.single()))
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `renders nothing when there are no notifications`() =
        runComposeUiTest {
            setContent {
                MaterialTheme {
                    Box(Modifier.fillMaxSize()) {
                        notificationCenter(messages = emptyList(), selectedSeverity = null, send = {})
                    }
                }
            }

            onAllNodesWithTag("notification-center").assertCountEquals(0)
        }
}
