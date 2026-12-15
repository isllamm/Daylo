package app.daylo.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The bright colors. Text on top of them is always [Ink], in light and dark mode. */
object DayloPalette {
    val Lime = Color(0xFFC5F05A)
    val Green = Color(0xFF2ED47A)
    val Teal = Color(0xFF20D4B4)
    val Aqua = Color(0xFF3CC8FF)
    val Blue = Color(0xFF6E86FF)
    val Violet = Color(0xFFB98CFF)
    val Coral = Color(0xFFFF6B6B)
    val Orange = Color(0xFFFF8A1F)
    val Yellow = Color(0xFFFFD23F)
    val Ink = Color(0xFF111111)
    val White = Color(0xFFFFFFFF)
}

/** One color per part of the app, the same everywhere (tiles, list icons, charts). */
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

@Immutable
data class DayloColors(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val line: Color,
    val text: Color,
    val textMuted: Color,
    /** Solid buttons and the selected Today tab. */
    val button: Color,
    val onButton: Color,
    val glassTint: Color,
    val glassHighlight: Color,
    val glassLowlight: Color,
    val glassEdge: Color,
    val isDark: Boolean,
)

val LightDayloColors = DayloColors(
    background = Color(0xFFF4F4F6),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFECECF0),
    line = Color(0xFFECECF0),
    text = Color(0xFF111111),
    textMuted = Color(0xFF5F5F69),
    button = Color(0xFF111111),
    onButton = Color(0xFFFFFFFF),
    glassTint = Color.White.copy(alpha = 0.38f),
    glassHighlight = Color.White.copy(alpha = 0.95f),
    glassLowlight = Color.White.copy(alpha = 0.45f),
    glassEdge = Color.White.copy(alpha = 0.55f),
    isDark = false,
)

val DarkDayloColors = DayloColors(
    background = Color(0xFF0D0D0F),
    surface = Color(0xFF1B1B20),
    surfaceAlt = Color(0xFF2A2A31),
    line = Color(0xFF26262C),
    text = Color(0xFFF4F4F6),
    textMuted = Color(0xFFA2A2AD),
    button = Color(0xFFF4F4F6),
    onButton = Color(0xFF111111),
    glassTint = Color(0xFF222228).copy(alpha = 0.45f),
    glassHighlight = Color.White.copy(alpha = 0.32f),
    glassLowlight = Color.White.copy(alpha = 0.08f),
    glassEdge = Color.White.copy(alpha = 0.12f),
    isDark = true,
)

internal val LocalDayloColors = staticCompositionLocalOf { LightDayloColors }
