package app.daylo.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle

/** Links scrolling content behind floating Liquid Glass surfaces. */
expect class DayloGlassState

@Composable
expect fun rememberDayloGlassState(): DayloGlassState

/** Place BEFORE `.background(...)` on the content that scrolls behind Liquid Glass. */
expect fun Modifier.dayloGlassSource(state: DayloGlassState): Modifier

/** Applies Liquid Glass (shader refraction on Android 13+/iOS, frosted fallback on older Android). */
expect fun Modifier.dayloLiquidGlass(state: DayloGlassState, shape: Shape, tint: Color): Modifier

/** Soft moving northern-lights gradient background. Place `.clip(shape)` before this for rounded corners. */
expect fun Modifier.dayloAurora(colors: List<Color>, background: Color, intensity: Float = 0.45f): Modifier

/** Smoothly rolls digits when [value] changes (supports Arabic-Indic digits via [format]). */
@Composable
expect fun DayloRollingNumber(
    value: Long,
    style: TextStyle,
    color: Color,
    format: (Long) -> String,
    modifier: Modifier = Modifier,
)

/** Animated colored light travelling around a field border. Do NOT place `.clip(...)` before this. */
expect fun Modifier.dayloGlowBorder(shape: Shape, colors: List<Color>, enabled: Boolean): Modifier

/** Subtle light sweep through text letters (e.g. "Thinking…"). */
expect fun Modifier.dayloTextShine(enabled: Boolean): Modifier

/** Breathing glass orb of light representing the AI Assistant. */
@Composable
expect fun DayloAiOrb(
    colors: List<Color>,
    modifier: Modifier = Modifier,
    active: Boolean = false,
)

/** Micro-celebration burst when [trigger] flips. Do NOT place `.clip(...)` before this. */
expect fun Modifier.dayloPop(trigger: Boolean, colors: List<Color>): Modifier

/** Gentle horizontal shake when [trigger] changes to a new non-null value. */
expect fun Modifier.dayloShake(trigger: Any?): Modifier

/** Drives full-screen paper confetti celebrations. */
expect class DayloConfettiState {
    fun celebrate()
    fun burst()
}

@Composable
expect fun rememberDayloConfettiState(): DayloConfettiState

/** Renders confetti particles in front of the screen content. */
expect fun Modifier.dayloConfetti(state: DayloConfettiState): Modifier
