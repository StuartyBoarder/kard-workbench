package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.Shapes
import androidx.compose.material.Typography
import androidx.compose.material.darkColors
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object Palette {
    val Background = Color(0xFF070B16)
    val Glow = Color(0x332B4DFF)
    val Surface = Color(0xFF111A2E)
    val Raised = Color(0xFF16223A)
    val Sunken = Color(0xFF0B1222)
    val Border = Color(0xFF2A3A5F)
    val BorderSoft = Color(0xFF1D2942)
    val Primary = Color(0xFF7C9CFF)
    val PrimaryDeep = Color(0xFF4F6FE8)
    val Secondary = Color(0xFF45D6E8)
    val Success = Color(0xFF5FD6A3)
    val Warning = Color(0xFFFFC86B)
    val Error = Color(0xFFFF6F7D)
    val Text = Color(0xFFE9EEFF)
    val Muted = Color(0xFF9AA8C9)
    val Faint = Color(0xFF63729A)
}

internal val AppSelectionColors =
    TextSelectionColors(
        handleColor = Palette.Secondary,
        backgroundColor = Palette.Secondary.copy(alpha = 0.35f),
    )

internal val DarkColors =
    darkColors(
        primary = Palette.Primary,
        primaryVariant = Palette.PrimaryDeep,
        secondary = Palette.Secondary,
        background = Palette.Background,
        surface = Palette.Surface,
        error = Palette.Error,
        onPrimary = Palette.Background,
        onSecondary = Palette.Background,
        onBackground = Palette.Text,
        onSurface = Palette.Text,
        onError = Color.White,
    )

internal val AppTypography =
    Typography(
        h6 =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Palette.Text,
            ),
        subtitle1 =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Palette.Text,
            ),
        body1 = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, color = Palette.Text),
        body2 = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, color = Palette.Muted),
        button = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, fontWeight = FontWeight.Bold),
        caption = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Palette.Muted),
        overline =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = Palette.Faint,
            ),
    )

internal val AppShapes =
    Shapes(
        small = RoundedCornerShape(8.dp),
        medium = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        large = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    )

internal fun monoStyle(
    size: Int = 12,
    color: Color = Palette.Text,
) = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = size.sp,
    color = color,
)
