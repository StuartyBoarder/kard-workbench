package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.ui.graphics.luminance
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ThemeTest {
    @Test
    fun `light theme puts dark text on a light background`() {
        // when
        val colors = paletteFor(ThemeMode.LIGHT)

        // then
        colors.isLight.shouldBeTrue()
        colors.background.luminance() shouldBeGreaterThan colors.text.luminance()
    }

    @Test
    fun `dark theme puts light text on a dark background`() {
        // when
        val colors = paletteFor(ThemeMode.DARK)

        // then
        colors.isLight.shouldBeFalse()
        colors.text.luminance() shouldBeGreaterThan colors.background.luminance()
    }

    @Test
    fun `the app starts in the dark theme`() {
        // expect
        KardReaderUiState().themeMode shouldBe ThemeMode.DARK
    }
}
