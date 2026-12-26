package io.github.stuartyboarder.kardworkbench.app.common.dialog

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.successfulItsoRead
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import kotlin.math.abs

@OptIn(ExperimentalTestApi::class)
class CardDetailsDialogUiTest {
    @Test
    fun `uses the available width and keeps actions and tree values inside a phone sized window`() =
        runSkikoComposeUiTest(size = Size(720f, 1600f), density = Density(2f)) {
            // given: a 360 x 800 dp phone window
            setContent {
                MaterialTheme {
                    CardDetailsDialog(DetailsView(detailsTree("ITSO Shell", successfulItsoRead())), onDismiss = {})
                }
            }

            // then: all text fits inside the dialog's width (360 dp minus 16 dp margins)
            val labels = listOf("Expand", "Collapse", "Close", "ITSO Shell", "Shell Environment")
            labels.forEach { label ->
                assertFitsWithinDialog(label)
            }

            // and: action labels are not squashed into a narrow column
            listOf("Expand", "Collapse", "Close").forEach { label ->
                val bounds = onNodeWithText(label, useUnmergedTree = true).getBoundsInRoot()
                ((bounds.right - bounds.left) >= 30.dp) shouldBe true
            }

            // when: expanding the full tree
            onNodeWithText("Expand").performClick()

            // then: deeper nodes still fit within the dialog
            listOf("2018-11-21", "633597").forEach { label ->
                assertFitsWithinDialog(label)
            }

            // and: a node's value stays on the same line as its label
            val labelBounds = onNodeWithText("Expiry Date", useUnmergedTree = true).getBoundsInRoot()
            val valueBounds = onNodeWithText("2018-11-21", useUnmergedTree = true).getBoundsInRoot()
            (abs(labelBounds.top.value - valueBounds.top.value) < 1f) shouldBe true
            (valueBounds.left >= labelBounds.right) shouldBe true
        }

    private fun ComposeUiTest.assertFitsWithinDialog(label: String) {
        val node = onNodeWithText(label, useUnmergedTree = true)
        node.assertIsDisplayed()
        val bounds = node.getBoundsInRoot()
        (bounds.left >= 0.dp) shouldBe true
        (bounds.right <= 328.dp) shouldBe true
    }
}
