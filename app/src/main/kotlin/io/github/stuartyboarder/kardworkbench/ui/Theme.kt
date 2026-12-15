package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

enum class ThemeMode {
    DARK,
    LIGHT,
}

/** The colours of a single app theme. */
@Immutable
internal data class AppColors(
    val isLight: Boolean,
    val success: Color,
    val warning: Color,
    val error: Color,
)

private val DarkPalette =
    AppColors(
        isLight = false,
        success = Color(0xFF5FD6A3),
        warning = Color(0xFFFFC86B),
        error = Color(0xFFFF6F7D),
    )

private val LightPalette =
    AppColors(
        isLight = true,
        success = Color(0xFF147A4C),
        warning = Color(0xFF9A5C00),
        error = Color(0xFFB3273A),
    )

internal fun paletteFor(mode: ThemeMode): AppColors =
    when (mode) {
        ThemeMode.DARK -> DarkPalette
        ThemeMode.LIGHT -> LightPalette
    }

/**
 * The theme toggle as the action rail should render it. Keeping this here means
 * views never need to know which [ThemeMode] is active.
 */
internal data class ThemeToggle(
    val shortcut: String,
    val label: String,
)

internal fun themeToggleFor(mode: ThemeMode): ThemeToggle =
    when (mode) {
        ThemeMode.DARK -> ThemeToggle(shortcut = "LT", label = "Light")
        ThemeMode.LIGHT -> ThemeToggle(shortcut = "DK", label = "Dark")
    }

internal val LocalAppColors = staticCompositionLocalOf { DarkPalette }

internal object AppTheme {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current
}

internal fun appMaterial3Colors(colors: AppColors) =
    if (colors.isLight) {
        lightColorScheme()
    } else {
        darkColorScheme()
    }

internal fun monoStyle(
    size: Int = 12,
    color: Color = Color.Unspecified,
) = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = size.sp,
    color = color,
)
