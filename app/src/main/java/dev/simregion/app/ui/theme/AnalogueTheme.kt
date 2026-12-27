package dev.simregion.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Monochrome hardware specification palette inspired by retro-hardware spec sheets.
 * Strictly paper white, neutral greys, pitch-black display glass, and a single glow LED accent.
 */
object AnalogueColors {
    val Paper = Color(0xFFFFFFFF)
    val Sweep = Color(0xFFF3F3F3)
    val SweepWall = Color(0xFFEFEFEF)
    val SweepFloor = Color(0xFFDEDEDE)
    val Rule = Color(0xFFD9D9D9)
    val Mute = Color(0xFFB3B3B3)
    val WarmGrey = Color(0xFF989692)
    val Sub = Color(0xFF686868)
    val SubDark = Color(0xFF595959)
    val Ink = Color(0xFF242424)
    val Screen = Color(0xFF0A0A0A)
    val PixelOff = Color(0xFF141414)
    val PixelDim = Color(0xFF3A3A3A)
    val ScreenRule = Color(0xFF222222)
    val ScreenTextSub = Color(0xFF8A8A8A)
    val Glow = Color(0xFF94FF88)
}

/**
 * Typography rules:
 * - Headings use quiet Medium weight with tightened tracking (never heavy Bold).
 * - Monospace is strictly reserved for Latin codes and numeric telemetry (never Chinese text).
 */
object AnalogueType {
    val HeroTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 27.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.8).sp,
        color = AnalogueColors.Ink
    )

    val HeroSubtitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 25.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.6).sp,
        color = AnalogueColors.Sub
    )

    val SectionTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp,
        color = AnalogueColors.Ink
    )

    val RowTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = AnalogueColors.Ink
    )

    val RowBody = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = AnalogueColors.Sub
    )

    val LabelZh = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = AnalogueColors.Sub
    )

    val Footnote = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = AnalogueColors.Sub
    )

    // Strictly Latin + digits only
    val MonoEyebrow = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp,
        color = AnalogueColors.Sub
    )

    val MonoCode = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.6.sp,
        color = AnalogueColors.Sub
    )

    val MonoValue = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.4.sp,
        color = AnalogueColors.Ink
    )

    val ScreenMono = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.6.sp,
        color = Color(0xFFC8C8C8)
    )

    val ScreenMonoSub = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 9.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.6.sp,
        color = AnalogueColors.ScreenTextSub
    )
}

private val SimRegionColorScheme = lightColorScheme(
    primary = AnalogueColors.Ink,
    onPrimary = AnalogueColors.Paper,
    secondary = AnalogueColors.Sub,
    onSecondary = AnalogueColors.Paper,
    background = AnalogueColors.Paper,
    onBackground = AnalogueColors.Ink,
    surface = AnalogueColors.Paper,
    onSurface = AnalogueColors.Ink,
    surfaceVariant = AnalogueColors.Sweep,
    onSurfaceVariant = AnalogueColors.Sub,
    outline = AnalogueColors.Rule
)

@Composable
fun SimRegionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SimRegionColorScheme,
        typography = Typography(
            bodyLarge = AnalogueType.RowTitle,
            bodyMedium = AnalogueType.RowBody,
            bodySmall = AnalogueType.Footnote
        ),
        content = content
    )
}
