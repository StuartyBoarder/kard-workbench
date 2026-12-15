package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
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
    val border: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val text: Color,
    val muted: Color,
)

private val DarkPalette =
    AppColors(
        isLight = false,
        border = Color(0xFF2A3A5F),
        success = Color(0xFF5FD6A3),
        warning = Color(0xFFFFC86B),
        error = Color(0xFFFF6F7D),
        text = Color(0xFFE9EEFF),
        muted = Color(0xFF9AA8C9),
    )

private val LightPalette =
    AppColors(
        isLight = true,
        border = Color(0xFFC6D1E6),
        success = Color(0xFF147A4C),
        warning = Color(0xFF9A5C00),
        error = Color(0xFFB3273A),
        text = Color(0xFF18202F),
        muted = Color(0xFF55627C),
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

// internal fun appSelectionColors(colors: AppColors) =
//    TextSelectionColors(
//        handleColor = colors.secondary,
//        backgroundColor = colors.secondary.copy(alpha = 0.35f),
//    )

@Composable
internal fun appTypography(colors: AppColors): Typography {
    val defaults = Typography().copy()
    return defaults.copy(
        titleSmall = defaults.titleSmall.copy(color = MaterialTheme.colorScheme.primaryContainer),
    )
//    return Typography(
//        titleMedium = typographyTok
//        h6 =
//            TextStyle(
//                fontFamily = FontFamily.SansSerif,
//                fontSize = 20.sp,
//                fontWeight = FontWeight.Bold,
//                color = colors.text,
//            ),
//        subtitle1 =
//            TextStyle(
//                fontFamily = FontFamily.SansSerif,
//                fontSize = 14.sp,
//                fontWeight = FontWeight.Bold,
//                color = colors.text,
//            ),
//        body1 = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, color = colors.text),
//        body2 = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, color = colors.muted),
//        button = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, fontWeight = FontWeight.Bold),
//        caption = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = colors.muted),
//        overline =
//            TextStyle(
//                fontFamily = FontFamily.SansSerif,
//                fontSize = 11.sp,
//                fontWeight = FontWeight.Bold,
//                color = colors.muted,
//            ),
//    )
}

internal fun monoStyle(
    size: Int = 12,
    color: Color,
) = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = size.sp,
    color = color,
)
