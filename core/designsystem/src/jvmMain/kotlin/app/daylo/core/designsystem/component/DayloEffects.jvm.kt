package app.daylo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle

@Composable
actual fun DayloGlintRoot(content: @Composable () -> Unit) = content()

@Stable
actual class DayloGlassState

@Composable
actual fun rememberDayloGlassState(): DayloGlassState = remember { DayloGlassState() }

actual fun Modifier.dayloGlassSource(state: DayloGlassState): Modifier = this

actual fun Modifier.dayloLiquidGlass(
    state: DayloGlassState,
    shape: Shape,
    tint: Color,
    style: DayloGlassStyle,
): Modifier = background(tint, shape)

actual fun Modifier.dayloAurora(colors: List<Color>, background: Color, intensity: Float): Modifier {
    val top = colors.firstOrNull()?.copy(alpha = (intensity * 0.4f).coerceIn(0f, 1f)) ?: background
    return background(Brush.verticalGradient(listOf(top, background)))
}

actual fun Modifier.dayloMeshGradient(colors: List<Color>, enabled: Boolean): Modifier =
    if (!enabled || colors.isEmpty()) this else background(Brush.verticalGradient(colors))

@Stable
actual class DayloTiltState

@Composable
actual fun rememberDayloTiltState(): DayloTiltState = remember { DayloTiltState() }

actual fun Modifier.dayloTilt(state: DayloTiltState, subtle: Boolean, enabled: Boolean): Modifier = this

actual fun Modifier.dayloFoil(
    tilt: DayloTiltState,
    style: DayloFoilStyle,
    intensity: Float,
    enabled: Boolean,
): Modifier = this

actual fun Modifier.dayloDisintegrate(progress: () -> Float): Modifier = alpha((1f - progress()).coerceIn(0f, 1f))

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

@Composable
actual fun DayloStreamingText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier,
) {
    DayloText(text, modifier = modifier, style = style, color = color)
}

@Composable
actual fun DayloTypewriterText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier,
    playing: Boolean,
) {
    DayloText(text, modifier = modifier, style = style, color = color)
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

actual fun Modifier.dayloPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float,
    enabled: Boolean,
): Modifier = this

@Stable
actual class DayloShockwaveState {
    actual fun trigger() = Unit
}

@Composable
actual fun rememberDayloShockwaveState(): DayloShockwaveState = remember { DayloShockwaveState() }

actual fun Modifier.dayloShockwave(state: DayloShockwaveState, enabled: Boolean): Modifier = this

actual fun Modifier.dayloPop(trigger: Boolean, colors: List<Color>): Modifier = this

actual fun Modifier.dayloShake(trigger: Any?): Modifier = this

@Composable
actual fun DayloShimmerGroup(content: @Composable () -> Unit) = content()

actual fun Modifier.dayloShimmer(enabled: Boolean): Modifier = this

actual fun Modifier.dayloSkeleton(shape: Shape, color: Color): Modifier = background(color, shape)

@Composable
actual fun DayloAutoSkeleton(
    loading: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit,
) = content()

actual fun Modifier.dayloBreathing(enabled: Boolean): Modifier = this

actual fun Modifier.dayloPulse(enabled: Boolean): Modifier = this

actual fun Modifier.dayloFloating(enabled: Boolean): Modifier = this

@Stable
actual class DayloConfettiState {
    actual fun celebrate() = Unit
    actual fun burst() = Unit
}

@Composable
actual fun rememberDayloConfettiState(): DayloConfettiState = remember { DayloConfettiState() }

actual fun Modifier.dayloConfetti(state: DayloConfettiState): Modifier = this
