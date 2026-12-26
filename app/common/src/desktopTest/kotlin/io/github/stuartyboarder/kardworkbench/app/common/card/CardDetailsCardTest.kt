package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.stuartyboarder.kardworkbench.app.common.ipe
import io.github.stuartyboarder.kardworkbench.app.common.successfulItsoRead
import io.github.stuartyboarder.kardworkbench.emv.api.EmvApplicationSummary
import io.github.stuartyboarder.kardworkbench.emv.api.EmvCardSummary
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import kotlinx.datetime.LocalDate
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Test

class CardDetailsCardTest {
    @Test
    fun `disables details when no card result is present`() =
        runComposeUiTest {
            // when
            setContent {
                MaterialTheme {
                    CardDetailsCard()
                }
            }

            // then
            onNodeWithText("Details").assertIsNotEnabled()
        }

    @Test
    fun `renders itso shell details and opens the details dialog`() =
        runComposeUiTest {
            // given
            val result = successfulItsoRead()

            // when
            setContent {
                MaterialTheme {
                    CardDetailsCard(itsoShellResult = result)
                }
            }

            // then
            onNodeWithText("633597000100000014").assertIsDisplayed()
            onNodeWithText("Generic micro-processor").assertIsDisplayed()
            onNodeWithText("2018-11-21 (1F3A)").assertIsDisplayed()
            onNodeWithText("No IPEs").assertIsDisplayed()
            onNodeWithText("Details").assertIsEnabled().performClick()
            onNodeWithText("ITSO Shell").assertIsDisplayed()
            onNodeWithText("Close").performClick()
        }

    @Test
    fun `renders emv card details and opens the details dialog`() =
        runComposeUiTest {
            // given
            val result = emvResult()

            // when
            setContent {
                MaterialTheme {
                    CardDetailsCard(emvCardResult = result)
                }
            }

            // then
            onNodeWithText("411111******1111").assertIsDisplayed()
            onNodeWithText("VISA DEBIT").assertIsDisplayed()
            onNodeWithText("Details").assertIsEnabled().performClick()
            onNodeWithText("EMV Card").assertIsDisplayed()
        }

    @Test
    fun `shows itso details when both card results are present`() =
        runComposeUiTest {
            // given
            val itso = successfulItsoRead()
            val emv = emvResult()

            // when
            setContent {
                MaterialTheme {
                    CardDetailsCard(itsoShellResult = itso, emvCardResult = emv)
                }
            }

            // then
            onNodeWithText("633597000100000014").assertIsDisplayed()
            onNodeWithText("411111******1111").assertDoesNotExist()
        }

    @Test
    fun `opens only the shell environment when the shell panel is clicked`() =
        runComposeUiTest {
            // given
            setContent {
                MaterialTheme {
                    CardDetailsCard(itsoShellResult = successfulItsoRead())
                }
            }

            // when
            onNodeWithText("633597000100000014").performClick()

            // then
            onNodeWithText("Shell Environment").assertIsDisplayed()
            onNodeWithText("Sector Size").assertExists()
            onNodeWithText("ITSO Shell").assertDoesNotExist()
            onNodeWithText("Directory").assertDoesNotExist()
        }

    @Test
    fun `opens only the clicked ipe when an ipe panel is clicked`() =
        runComposeUiTest {
            // given
            val expiry = ItsoDate.Valid(date = LocalDate(2030, 1, 1), rawBits = 0x1F3A)
            val result =
                successfulItsoRead().copy(
                    ipes =
                        listOf(
                            IpeData.UnparsedIpeData(
                                entryIndex = 0,
                                entry = ipe(oid = 111, type = 2, subType = 0, expiryDate = expiry),
                                payload = ByteString(),
                                reason = IpeParseFailureReason.UnsupportedTyp,
                            ),
                            IpeData.UnparsedIpeData(
                                entryIndex = 1,
                                entry = ipe(oid = 222, type = 2, subType = 0, expiryDate = expiry),
                                payload = ByteString(),
                                reason = IpeParseFailureReason.UnsupportedTyp,
                            ),
                        ),
                )
            setContent {
                MaterialTheme {
                    CardDetailsCard(itsoShellResult = result)
                }
            }

            // when
            onNodeWithText("222").performClick()

            // then
            onNodeWithText("IPE OID 222").assertIsDisplayed()
            onNodeWithText("IPE OID 111").assertDoesNotExist()
            onNodeWithText("Shell Environment").assertDoesNotExist()
        }

    @Test
    fun `opens only the clicked application when an emv application panel is clicked`() =
        runComposeUiTest {
            // given
            setContent {
                MaterialTheme {
                    CardDetailsCard(emvCardResult = emvResult())
                }
            }

            // when
            onNodeWithText("VISA DEBIT").performClick()

            // then
            onNodeWithText("Application 1").assertIsDisplayed()
            onNodeWithText("EMV Card").assertDoesNotExist()
        }

    private fun emvResult() =
        ReadEmvCardResult.Success(
            EmvCardSummary(
                maskedPan = "411111******1111",
                type = "VISA",
                expiryDate = LocalDate(2029, 12, 31),
                applications = listOf(EmvApplicationSummary("VISA DEBIT", "A0000000031010")),
                readTimeMs = 12,
            ),
        )
}
