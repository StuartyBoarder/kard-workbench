package io.github.stuartyboarder.kardworkbench.ui.card

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.ui.ApduField
import io.github.stuartyboarder.kardworkbench.ui.ApduState
import io.github.stuartyboarder.kardworkbench.ui.KardReaderIntent
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ApduCardTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `shows the preview and disables send when not enabled`() =
        runComposeUiTest {
            // given
            val state =
                ApduState(
                    cla = "00",
                    ins = "A4",
                    p1 = "04",
                    p2 = "00",
                    data = "A0000000031010",
                    le = "00",
                )

            // when
            setContent {
                MaterialTheme {
                    apduCard(
                        apduState = state,
                        enabled = false,
                        send = {},
                    )
                }
            }

            // then
            onNodeWithText("00 A4 04 00 A0000000031010 00").assertExists()
            onNodeWithText("SEND APDU").assertIsNotEnabled()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `sends field changes and the send intent when enabled`() =
        runComposeUiTest {
            // given
            val intents = mutableListOf<KardReaderIntent>()
            val state = ApduState(cla = "00", ins = "A4", p1 = "00", p2 = "00")

            setContent {
                MaterialTheme {
                    apduCard(
                        apduState = state,
                        enabled = true,
                        send = { intents += it },
                    )
                }
            }

            // when
            onAllNodesWithText("00", useUnmergedTree = true)[0].performTextReplacement("80")
            onNodeWithText("SEND APDU").assertIsEnabled().performClick()

            // then
            intents.first() shouldBe KardReaderIntent.SetApduField(ApduField.CLA, "80")
            intents.last() shouldBe KardReaderIntent.SendApdu
            intents.last() shouldBe KardReaderIntent.SendApdu
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `selecting a stored apdu sends the apply intent`() =
        runComposeUiTest {
            // given
            val intents = mutableListOf<KardReaderIntent>()
            val state = ApduState(storedApduNames = listOf("SELECT MF"))

            setContent {
                MaterialTheme {
                    apduCard(apduState = state, enabled = true, send = { intents += it })
                }
            }

            // when
            onNodeWithText("STORED").performClick()
            onNodeWithText("SELECT MF").performClick()

            // then
            intents shouldBe listOf(KardReaderIntent.ApplyStoredApdu("SELECT MF"))
        }
}
