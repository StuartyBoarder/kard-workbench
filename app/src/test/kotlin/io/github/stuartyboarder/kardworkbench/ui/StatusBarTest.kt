package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class StatusBarTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows a count for each severity present`() =
        runComposeUiTest {
            val messages =
                listOf(
                    UserMessage(MessageId.SELECT_FILE, MessageSeverity.ERROR, "first"),
                    UserMessage(MessageId.READ_RECORD, MessageSeverity.ERROR, "second"),
                    UserMessage(MessageId.CONNECT_READER, MessageSeverity.WARNING, "third"),
                )

            setContent {
                statusBar(
                    isBusy = false,
                    logCount = 0,
                    messages = messages,
                    selectedSeverity = null,
                    onSelectSeverity = {},
                    onDismissAll = {},
                )
            }

            onNodeWithTag("notification-badge-ERROR").assertIsDisplayed()
            onNodeWithTag("notification-badge-WARNING").assertIsDisplayed()
            onAllNodesWithTag("notification-badge-INFO").assertCountEquals(0)
            onNode(hasText("2"), useUnmergedTree = true).assertIsDisplayed()
            onNode(hasText("1"), useUnmergedTree = true).assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `clicking a badge reports the severity`() =
        runComposeUiTest {
            var selected: MessageSeverity? = null
            val messages =
                listOf(UserMessage(MessageId.SELECT_FILE, MessageSeverity.ERROR, "first"))

            setContent {
                statusBar(
                    isBusy = false,
                    logCount = 0,
                    messages = messages,
                    selectedSeverity = null,
                    onSelectSeverity = { selected = it },
                    onDismissAll = {},
                )
            }

            onNodeWithTag("notification-badge-ERROR").performClick()

            selected shouldBe MessageSeverity.ERROR
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `clicking dismiss all reports the action`() =
        runComposeUiTest {
            var dismissed = false
            val messages =
                listOf(UserMessage(MessageId.SELECT_FILE, MessageSeverity.ERROR, "first"))

            setContent {
                statusBar(
                    isBusy = false,
                    logCount = 0,
                    messages = messages,
                    selectedSeverity = null,
                    onSelectSeverity = {},
                    onDismissAll = { dismissed = true },
                )
            }

            onNodeWithTag("notification-dismiss-all").performClick()

            dismissed shouldBe true
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows no badges when there are no notifications`() =
        runComposeUiTest {
            setContent {
                statusBar(
                    isBusy = false,
                    logCount = 0,
                    messages = emptyList(),
                    selectedSeverity = null,
                    onSelectSeverity = {},
                    onDismissAll = {},
                )
            }

            onAllNodesWithTag("notification-badge-ERROR").assertCountEquals(0)
            onAllNodesWithTag("notification-badge-WARNING").assertCountEquals(0)
            onAllNodesWithTag("notification-badge-INFO").assertCountEquals(0)
            onAllNodesWithTag("notification-dismiss-all").assertCountEquals(0)
        }
}
