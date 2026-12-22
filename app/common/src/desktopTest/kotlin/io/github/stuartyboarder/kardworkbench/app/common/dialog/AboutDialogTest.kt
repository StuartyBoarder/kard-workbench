package io.github.stuartyboarder.kardworkbench.app.common.dialog

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class AboutDialogTest {
    @Test
    fun `shows about information and dismisses`() =
        runComposeUiTest {
            // given
            val intents = mutableListOf<KardReaderIntent>()

            // when
            setContent {
                MaterialTheme {
                    aboutDialog(
                        isVisible = true,
                        version = "1.2.3",
                        appLicense = "MIT License\nCopyright",
                        librariesJson = """{"libraries":[],"licenses":{}}""",
                        send = { intents += it },
                    )
                }
            }

            // then
            onNodeWithText("About Kard Workbench", substring = true).assertIsDisplayed()
            onNodeWithText("Kard Workbench 1.2.3").assertIsDisplayed()
            onNodeWithText("Close").performClick()
            intents shouldBe listOf(KardReaderIntent.DismissAbout)
        }

    @Test
    fun `does not render when not visible`() =
        runComposeUiTest {
            // when
            setContent {
                MaterialTheme {
                    aboutDialog(
                        isVisible = false,
                        version = "1.2.3",
                        appLicense = "MIT License",
                        librariesJson = """{"libraries":[],"licenses":{}}""",
                        send = {},
                    )
                }
            }

            // then
            onNodeWithText("About Kard Workbench").assertDoesNotExist()
        }
}
