package io.github.stuartyboarder.kardworkbench.ui.card

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.ui.ScriptState
import org.junit.jupiter.api.Test

class ScriptCardTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `disables step and run until a script is loaded`() =
        runComposeUiTest {
            setContent {
                scriptCard(
                    state = ScriptState(),
                    enabled = true,
                    send = {},
                    loadScript = {},
                )
            }

            onNodeWithText("STEP").assertIsNotEnabled()
            onNodeWithText("RUN").assertIsNotEnabled()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `enables step and run once a script is loaded`() =
        runComposeUiTest {
            setContent {
                scriptCard(
                    state = ScriptState(file = "script.json", line = "1: SELECT MF"),
                    enabled = true,
                    send = {},
                    loadScript = {},
                )
            }

            onNodeWithText("STEP").assertIsEnabled()
            onNodeWithText("RUN").assertIsEnabled()
        }
}
