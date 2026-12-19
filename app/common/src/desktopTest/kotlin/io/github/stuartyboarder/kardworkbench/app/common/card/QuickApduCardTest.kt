package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.QuickFieldId
import io.github.stuartyboarder.kardworkbench.app.common.ReadBinaryState
import io.github.stuartyboarder.kardworkbench.app.common.ReadFileState
import io.github.stuartyboarder.kardworkbench.app.common.ReadRecordState
import io.github.stuartyboarder.kardworkbench.app.common.SelectFileState
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class QuickApduCardTest {
    @Test
    fun `disables quick actions when not enabled`() =
        runComposeUiTest {
            // when
            setContent {
                MaterialTheme {
                    QuickApduCard(
                        selectFileState = SelectFileState(),
                        readBinaryState = ReadBinaryState(),
                        readRecordState = ReadRecordState(),
                        readFileState = ReadFileState(),
                        enabled = false,
                        send = {},
                    )
                }
            }

            // then
            onNodeWithText("Select").assertIsNotEnabled()
            onAllNodesWithText("Read")[0].assertIsNotEnabled()
            onNodeWithText("Binary").assertIsNotEnabled()
            onNodeWithText("Record").assertIsNotEnabled()
        }

    @Test
    fun `sends field changes and quick actions`() =
        runComposeUiTest {
            // given
            val intents = mutableListOf<KardReaderIntent>()

            setContent {
                MaterialTheme {
                    QuickApduCard(
                        selectFileState = SelectFileState(fid = "0006"),
                        readBinaryState = ReadBinaryState(p1p2 = "0000", le = "00"),
                        readRecordState = ReadRecordState(record = "1", sfi = "1"),
                        readFileState = ReadFileState(fileId = "0006", sfi = "1"),
                        enabled = true,
                        send = { intents += it },
                    )
                }
            }

            // when
            onAllNodesWithText("0006")[0].performTextReplacement("3F00")
            onNodeWithText("Select").assertIsEnabled().performClick()
            onAllNodesWithText("Read")[0].performClick()
            onAllNodesWithText("1")[0].performTextReplacement("2")
            onNodeWithText("Binary").performClick()
            onNodeWithText("Record").performClick()

            // then
            intents.first() shouldBe KardReaderIntent.SetQuickField(QuickFieldId.SELECT_FID, "3F00")
            intents shouldContain KardReaderIntent.SelectFile
            intents shouldContain KardReaderIntent.ReadBinary
            intents shouldContain KardReaderIntent.SetQuickField(QuickFieldId.RECORD_NUM, "2")
            intents shouldContain KardReaderIntent.ReadBinaryFile
            intents shouldContain KardReaderIntent.ReadRecordFile
        }

    @Test
    fun `sends quick actions in compact layout`() =
        runComposeUiTest {
            // given
            val intents = mutableListOf<KardReaderIntent>()

            setContent {
                MaterialTheme {
                    QuickApduCard(
                        selectFileState = SelectFileState(),
                        readBinaryState = ReadBinaryState(),
                        readRecordState = ReadRecordState(),
                        readFileState = ReadFileState(),
                        enabled = true,
                        send = { intents += it },
                        compact = true,
                    )
                }
            }

            // when
            onNodeWithText("Select").performClick()
            onNodeWithText("Binary").performClick()

            // then
            intents shouldContain KardReaderIntent.SelectFile
            intents shouldContain KardReaderIntent.ReadBinaryFile
        }
}
