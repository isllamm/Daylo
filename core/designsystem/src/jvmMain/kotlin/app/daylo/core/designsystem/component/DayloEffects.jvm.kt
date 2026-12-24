package app.daylo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle

@Stable
actual class DayloGlassState

@Composable
actual fun rememberDayloGlassState(): DayloGlassState = remember { DayloGlassState() }

actual fun Modifier.dayloGlassSource(state: DayloGlassState): Modifier = this

actual fun Modifier.dayloLiquidGlass(state: DayloGlassState, shape: Shape, tint: Color): Modifier =
    background(tint, shape)

actual fun Modifier.dayloAurora(colors: List<Color>, background: Color, intensity: Float): Modifier {
    val top = colors.firstOrNull()?.copy(alpha = (intensity * 0.4f).coerceIn(0f, 1f)) ?: background
    return background(Brush.verticalGradient(listOf(top, background)))
}

@Composable
actual fun DayloRollingNumber(
    value: Long,
    style: TextStyle,
    color: Color,
    format: (Long) -> String,
    modifier: Modifier,
) {
    DayloText(format(value), modifier = modifier, style = style, color = color, maxLines = 1)
}

actual fun Modifier.dayloGlowBorder(shape: Shape, colors: List<Color>, enabled: Boolean): Modifier = this

actual fun Modifier.dayloTextShine(enabled: Boolean): Modifier = this

@Composable
actual fun DayloAiOrb(
    colors: List<Color>,
    modifier: Modifier,
    active: Boolean,
) {
    Box(modifier)
}

actual fun Modifier.dayloPop(trigger: Boolean, colors: List<Color>): Modifier = this

actual fun Modifier.dayloShake(trigger: Any?): Modifier = this

@Stable
actual class DayloConfettiState {
    actual fun celebrate() = Unit
    actual fun burst() = Unit
}

@Composable
actual fun rememberDayloConfettiState(): DayloConfettiState = remember { DayloConfettiState() }

actual fun Modifier.dayloConfetti(state: DayloConfettiState): Modifier = this
