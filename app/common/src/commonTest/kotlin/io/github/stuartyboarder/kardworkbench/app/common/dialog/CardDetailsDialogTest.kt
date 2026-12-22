package io.github.stuartyboarder.kardworkbench.app.common.dialog

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.math.abs

class CardDetailsDialogTest {
    @Test
    fun `renders an expired date as its date value`() {
        // given
        val element = Json.parseToJsonElement("""{"kind":"io.example.Valid","date":"2000-01-01"}""")

        // when
        val tree = element.toTree("expiryDate")

        // then
        tree shouldBe TreeNode("expiryDate", "2000-01-01", expired = true)
    }

    @Test
    fun `renders an object with its discriminator and child fields`() {
        // given
        val element = Json.parseToJsonElement("""{"kind":"io.example.ShortRailNlc","nlc":"1234"}""")

        // when
        val tree = element.toTree("locationCode")

        // then
        tree shouldBe
            TreeNode(
                label = "locationCode",
                value = "ShortRailNlc",
                children = listOf(TreeNode("nlc", "1234")),
            )
    }

    @Test
    fun `labels array items by index`() {
        // given
        val element = Json.parseToJsonElement("""["a","b"]""")

        // when
        val tree = element.toTree("entries")

        // then
        tree shouldBe
            TreeNode(
                label = "entries",
                children = listOf(TreeNode("1", "a"), TreeNode("2", "b")),
            )
    }

    @Test
    fun `renders null as an em dash`() {
        // expect
        JsonNull.toTree("mcrn") shouldBe TreeNode("mcrn", "—")
    }

    @Test
    fun `marks a past expiry primitive as expired`() {
        // expect
        JsonPrimitive("2000-01-01").toTree("expiryDate") shouldBe
            TreeNode("expiryDate", "2000-01-01", expired = true)
    }

    @Test
    fun `does not mark a future expiry primitive as expired`() {
        // expect
        JsonPrimitive("2999-01-01").toTree("expiryDate") shouldBe
            TreeNode("expiryDate", "2999-01-01", expired = false)
    }

    @Test
    fun `collects every expandable path`() {
        // given
        val tree =
            TreeNode(
                label = "root",
                children =
                    listOf(
                        TreeNode("a", children = listOf(TreeNode("x"))),
                        TreeNode("b"),
                    ),
            )

        // expect
        tree.expandablePaths() shouldBe setOf("root", "root/a")
    }

    @Test
    fun `uses a custom root path when collecting paths`() {
        // given
        val tree = TreeNode("root", children = listOf(TreeNode("a", children = listOf(TreeNode("x")))))

        // expect
        tree.expandablePaths("start") shouldBe setOf("start", "start/a")
    }

    @Test
    fun `returns no paths for a leaf`() {
        // expect
        TreeNode("leaf").expandablePaths() shouldBe emptySet()
    }

    @ParameterizedTest
    @CsvSource(
        "expiryDate, Expiry Date",
        "isrn, ISRN",
        "ptyp, PTYP",
        "typ, TYP",
        "holderId, Holder Id",
    )
    fun `turns a field name into a readable label`(
        label: String,
        expected: String,
    ) {
        // expect
        prettyLabel(label) shouldBe expected
    }

    @ParameterizedTest
    @CsvSource(
        "2000-01-01, true",
        "2999-01-01, false",
        "not-a-date, false",
        "2000-01-01T10:00:00Z, true",
    )
    fun `reports whether a date string is in the past`(
        value: String,
        expected: Boolean,
    ) {
        // expect
        value.isPastDate() shouldBe expected
    }

    @Test
    fun `uses the full window for compact widths`() {
        // expect
        detailsDialogSize(360.dp, 800.dp) shouldBe DetailsDialogSize(360.dp, 800.dp)
        detailsDialogSize(599.dp, 800.dp) shouldBe DetailsDialogSize(599.dp, 800.dp)
    }

    @Test
    fun `uses sixty percent width and ninety percent height for wide windows`() {
        // when
        val atThreshold = detailsDialogSize(600.dp, 800.dp)
        val large = detailsDialogSize(1024.dp, 768.dp)

        // then
        atThreshold.width.shouldBeCloseTo(360.dp)
        atThreshold.height.shouldBeCloseTo(720.dp)
        large.width.shouldBeCloseTo(614.4.dp)
        large.height.shouldBeCloseTo(691.2.dp)
    }

    private fun Dp.shouldBeCloseTo(expected: Dp) {
        abs(value - expected.value) shouldBeLessThan 0.01f
    }
}
