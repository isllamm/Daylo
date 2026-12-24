package app.daylo.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Calm jewel & earth tones for Daylo 2.0.
 * Prefer [Daylo.colors] semantic accents (`sage`, `amber`, `cobalt`, `iris`, `rose`) and
 * [DayloSection.accent] so light and dark modes stay balanced and comfortable.
 */
object DayloPalette {
    val Lime = Color(0xFF5D9E4A)
    val Green = Color(0xFF249A74)
    val Teal = Color(0xFF1F8A6B)
    val Aqua = Color(0xFF2570B8)
    val Blue = Color(0xFF4C68C8)
    val Violet = Color(0xFF6B5CE0)
    val Coral = Color(0xFFD15460)
    val Orange = Color(0xFFC86D1F)
    val Yellow = Color(0xFFD69A28)
    val Ink = Color(0xFF17191C)
    val White = Color(0xFFFDFCFA)
}

/** Luminance-aware foreground color for text/icons rendered on top of a filled accent color. */
fun Color.onAccentColor(): Color = if (luminance() > 0.45f) DayloPalette.Ink else DayloPalette.White

/** One accent identity per area of the app, tuned separately for light and dark surfaces. */
enum class DayloSection(val color: Color) {
    Medicine(DayloPalette.Green),
    Water(DayloPalette.Aqua),
    Workout(DayloPalette.Coral),
    Reading(DayloPalette.Blue),
    Savings(DayloPalette.Lime),
    Bills(DayloPalette.Yellow),
    Expenses(DayloPalette.Orange),
    Notes(DayloPalette.Violet),
    Prayer(DayloPalette.Teal),
}

fun DayloSection.adaptiveColor(colors: DayloColors): Color = when (this) {
    DayloSection.Prayer -> colors.sage
    DayloSection.Medicine -> if (colors.isDark) Color(0xFF47C798) else Color(0xFF249A74)
    DayloSection.Water -> colors.cobalt
    DayloSection.Workout -> colors.rose
    DayloSection.Expenses -> colors.amber
    DayloSection.Bills -> if (colors.isDark) Color(0xFFE5B44C) else Color(0xFFC68B1B)
    DayloSection.Savings -> if (colors.isDark) Color(0xFF72C26A) else Color(0xFF4B8F45)
    DayloSection.Reading -> colors.iris
    DayloSection.Notes -> if (colors.isDark) Color(0xFFA98BF5) else Color(0xFF7458CC)
}

@Composable
@ReadOnlyComposable
fun DayloSection.accent(): Color = adaptiveColor(Daylo.colors)

@Immutable
data class DayloColors(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val line: Color,
    val text: Color,
    val textMuted: Color,
    /** Solid primary buttons. */
    val button: Color,
    val onButton: Color,
    /** Four restrained jewel/earth pillar accents. */
    val sage: Color,
    val amber: Color,
    val cobalt: Color,
    val iris: Color,
    val rose: Color,
    val glassTint: Color,
    val glassHighlight: Color,
    val glassLowlight: Color,
    val glassEdge: Color,
    val isDark: Boolean,
)

/** Warm Limestone (Light Mode). */
val LightDayloColors = DayloColors(
    background = Color(0xFFF5F2EB),
    surface = Color(0xFFFDFCFA),
    surfaceAlt = Color(0xFFEFEAE0),
    line = Color(0xFFE4DDD0),
    text = Color(0xFF17191C),
    textMuted = Color(0xFF646A73),
    button = Color(0xFF17191C),
    onButton = Color(0xFFFDFCFA),
    sage = Color(0xFF1F8A6B),
    amber = Color(0xFFC86D1F),
    cobalt = Color(0xFF2570B8),
    iris = Color(0xFF6253C8),
    rose = Color(0xFFC84552),
    glassTint = Color(0xFFFDFCFA).copy(alpha = 0.78f),
    glassHighlight = Color.White.copy(alpha = 0.92f),
    glassLowlight = Color(0xFFE4DDD0).copy(alpha = 0.45f),
    glassEdge = Color(0xFF17191C).copy(alpha = 0.08f),
    isDark = false,
)

/** Deep Obsidian (Dark Mode). */
val DarkDayloColors = DayloColors(
    background = Color(0xFF0B0E11),
    surface = Color(0xFF141920),
    surfaceAlt = Color(0xFF1C232D),
    line = Color(0xFF252E3B),
    text = Color(0xFFEFF3F7),
    textMuted = Color(0xFF8B96A5),
    button = Color(0xFFEFF3F7),
    onButton = Color(0xFF0B0E11),
    sage = Color(0xFF3CC89E),
    amber = Color(0xFFEC9A49),
    cobalt = Color(0xFF5EA8F0),
    iris = Color(0xFF9588F4),
    rose = Color(0xFFF07380),
    glassTint = Color(0xFF141920).copy(alpha = 0.80f),
    glassHighlight = Color.White.copy(alpha = 0.16f),
    glassLowlight = Color.White.copy(alpha = 0.05f),
    glassEdge = Color.White.copy(alpha = 0.12f),
    isDark = true,
)

internal val LocalDayloColors = staticCompositionLocalOf { LightDayloColors }
