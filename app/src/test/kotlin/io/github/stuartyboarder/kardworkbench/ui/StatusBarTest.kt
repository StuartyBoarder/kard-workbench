package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.app.common.MessageId
import io.github.stuartyboarder.kardworkbench.app.common.MessageSeverity
import io.github.stuartyboarder.kardworkbench.app.common.UserMessage
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class StatusBarTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows idle status and version`() =
        runComposeUiTest {
            // when
            setContent {
                MaterialTheme {
                    statusBar(
                        isBusy = false,
                        messages = emptyList(),
                        onSelectSeverity = {},
                        onDismissAll = {},
                    )
                }
            }

            // then
            onNodeWithText("Kard Workbench ${AppVersion.current}").assertExists()
            onNodeWithText("IDLE").assertExists()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `selects a severity and dismisses all messages`() =
        runComposeUiTest {
            // given
            val selected = mutableListOf<MessageSeverity>()
            var dismissed = 0
            val messages =
                listOf(
                    UserMessage(MessageId.SELECT_FILE, MessageSeverity.WARNING, "warn"),
                    UserMessage(MessageId.SEND_APDU, MessageSeverity.ERROR, "err"),
                )

            setContent {
                MaterialTheme {
                    statusBar(
                        isBusy = true,
                        messages = messages,
                        onSelectSeverity = { selected += it },
                        onDismissAll = { dismissed++ },
                    )
                }
            }

            // when
            onNodeWithText("WORKING").assertExists()
            onNodeWithText("W").performClick()
            onNodeWithText("Dismiss All").performClick()

            // then
            selected shouldBe listOf(MessageSeverity.WARNING)
            dismissed shouldBe 1
        }
}
