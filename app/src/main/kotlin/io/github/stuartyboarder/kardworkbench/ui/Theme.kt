package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.Colors
import androidx.compose.material.Shapes
import androidx.compose.material.Typography
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class ThemeMode {
    DARK,
    LIGHT,
}

/** The colours of a single app theme. */
@Immutable
internal data class AppColors(
    val isLight: Boolean,
    val background: Color,
    val glow: Color,
    val surface: Color,
    val raised: Color,
    val sunken: Color,
    val border: Color,
    val borderSoft: Color,
    val primary: Color,
    val primaryDeep: Color,
    val secondary: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val text: Color,
    val muted: Color,
    val faint: Color,
)

private val DarkPalette =
    AppColors(
        isLight = false,
        background = Color(0xFF070B16),
        glow = Color(0x332B4DFF),
        surface = Color(0xFF111A2E),
        raised = Color(0xFF16223A),
        sunken = Color(0xFF0B1222),
        border = Color(0xFF2A3A5F),
        borderSoft = Color(0xFF1D2942),
        primary = Color(0xFF7C9CFF),
        primaryDeep = Color(0xFF4F6FE8),
        secondary = Color(0xFF45D6E8),
        success = Color(0xFF5FD6A3),
        warning = Color(0xFFFFC86B),
        error = Color(0xFFFF6F7D),
        text = Color(0xFFE9EEFF),
        muted = Color(0xFF9AA8C9),
        faint = Color(0xFF63729A),
    )

private val LightPalette =
    AppColors(
        isLight = true,
        background = Color(0xFFF4F6FC),
        glow = Color(0x1A4F6FE8),
        surface = Color(0xFFFFFFFF),
        raised = Color(0xFFEEF2FB),
        sunken = Color(0xFFE8EDF7),
        border = Color(0xFFC6D1E6),
        borderSoft = Color(0xFFDCE4F2),
        primary = Color(0xFF3050C0),
        primaryDeep = Color(0xFF233EA0),
        secondary = Color(0xFF0B7A8C),
        success = Color(0xFF147A4C),
        warning = Color(0xFF9A5C00),
        error = Color(0xFFB3273A),
        text = Color(0xFF18202F),
        muted = Color(0xFF55627C),
        faint = Color(0xFF63708C),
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

internal fun appMaterialColors(colors: AppColors): Colors =
    if (colors.isLight) {
        lightColors(
            primary = colors.primary,
            primaryVariant = colors.primaryDeep,
            secondary = colors.secondary,
            background = colors.background,
            surface = colors.surface,
            error = colors.error,
            onPrimary = colors.background,
            onSecondary = colors.background,
            onBackground = colors.text,
            onSurface = colors.text,
            onError = Color.White,
        )
    } else {
        darkColors(
            primary = colors.primary,
            primaryVariant = colors.primaryDeep,
            secondary = colors.secondary,
            background = colors.background,
            surface = colors.surface,
            error = colors.error,
            onPrimary = colors.background,
            onSecondary = colors.background,
            onBackground = colors.text,
            onSurface = colors.text,
            onError = Color.White,
        )
    }

internal fun appSelectionColors(colors: AppColors) =
    TextSelectionColors(
        handleColor = colors.secondary,
        backgroundColor = colors.secondary.copy(alpha = 0.35f),
    )

internal fun appTypography(colors: AppColors) =
    Typography(
        h6 =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text,
            ),
        subtitle1 =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text,
            ),
        body1 = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, color = colors.text),
        body2 = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, color = colors.muted),
        button = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, fontWeight = FontWeight.Bold),
        caption = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = colors.muted),
        overline =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.faint,
            ),
    )

internal val AppShapes =
    Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(20.dp),
    )

internal fun monoStyle(
    size: Int = 12,
    color: Color,
) = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = size.sp,
    color = color,
)
