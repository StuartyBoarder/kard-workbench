package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kotest.matchers.shouldBe
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class ThemeToggleUiTest {
    @OptIn(ExperimentalTestApi::class)
    @ParameterizedTest(name = "{0} theme offers {1}")
    @CsvSource("DARK, Light", "LIGHT, Dark")
    fun `theme action toggles to the opposite theme`(
        themeMode: ThemeMode,
        label: String,
    ) = runComposeUiTest {
        // given
        val intents = mutableListOf<KardReaderIntent>()
        val colors = paletteFor(themeMode)

        setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppColors provides colors) {
                    actionRail(
                        enabled = true,
                        logSettings = emptyMap(),
                        themeToggle = themeToggleFor(themeMode),
                        send = { intents += it },
                    )
                }
            }
        }

        // when
        onNodeWithText(label).performClick()

        // then
        intents shouldBe listOf(KardReaderIntent.ToggleTheme)
    }
}
