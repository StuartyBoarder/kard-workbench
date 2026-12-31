package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.ThemeMode
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ActionRailTest {
    @Test
    fun `disables card actions when busy`() =
        runComposeUiTest {
            // when
            setContent {
                MaterialTheme {
                    actionRail(
                        enabled = false,
                        logSettings = CardLog.DEFAULT_LOG_SETTINGS,
                        themeMode = ThemeMode.DARK,
                        send = {},
                    )
                }
            }

            // then
            onNodeWithText("Read Card").assertIsNotEnabled()
            onNodeWithText("Advanced ▾").performClick()
            onNodeWithText("Read CMD2").assertIsNotEnabled()
            onNodeWithText("Read CMD7").assertIsNotEnabled()
            onNodeWithText("Read CMD12").assertIsNotEnabled()
            onNodeWithText("Read EMV").assertIsNotEnabled()
            onNodeWithText("About").assertIsEnabled()
        }

    @Test
    fun `sends intents for rail actions`() =
        runComposeUiTest {
            // given
            val intents = mutableListOf<KardReaderIntent>()

            setContent {
                MaterialTheme {
                    actionRail(
                        enabled = true,
                        logSettings = CardLog.DEFAULT_LOG_SETTINGS,
                        themeMode = ThemeMode.DARK,
                        send = { intents += it },
                    )
                }
            }

            // when
            onNodeWithText("Read Card").performClick()
            onNodeWithText("Advanced ▾").performClick()
            onNodeWithText("Read CMD2").performClick()
            onNodeWithText("Read CMD7").performClick()
            onNodeWithText("Read CMD12").performClick()
            onNodeWithText("Read EMV").performClick()
            onNodeWithText("About").performClick()

            // then
            intents shouldBe
                listOf(
                    KardReaderIntent.ReadCard,
                    KardReaderIntent.ReadShellCmd2,
                    KardReaderIntent.ReadShellCmd7,
                    KardReaderIntent.ReadShellCmd12,
                    KardReaderIntent.ReadEmvCard,
                    KardReaderIntent.OpenAbout,
                )
        }
}
