package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.ScriptState
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ScriptCardTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `disables step and run until a script is loaded`() =
        runComposeUiTest {
            // when
            setContent {
                MaterialTheme {
                    scriptCard(
                        state = ScriptState(),
                        enabled = true,
                        send = {},
                        loadScript = {},
                    )
                }
            }

            // then
            onNodeWithText("No script loaded").assertExists()
            onNodeWithText("STEP").assertIsNotEnabled()
            onNodeWithText("RUN").assertIsNotEnabled()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `sends step and run intents when a script is loaded`() =
        runComposeUiTest {
            // given
            val intents = mutableListOf<KardReaderIntent>()
            var loadCount = 0

            setContent {
                MaterialTheme {
                    scriptCard(
                        state = ScriptState(file = "script.json", line = "1: SELECT MF"),
                        enabled = true,
                        send = { intents += it },
                        loadScript = { loadCount++ },
                    )
                }
            }

            // when
            onNodeWithText("LOAD").performClick()
            onNodeWithText("STEP").assertIsEnabled().performClick()
            onNodeWithText("RUN").assertIsEnabled().performClick()

            // then
            loadCount shouldBe 1
            intents shouldBe listOf(KardReaderIntent.StepScript, KardReaderIntent.RunScript)
        }
}
