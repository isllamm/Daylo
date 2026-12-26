package app.daylo.core.designsystem.component

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloShapes

/** Provides Glint's shared animation clock and automatic Reduce Motion handling across the app. */
@Composable
expect fun DayloGlintRoot(content: @Composable () -> Unit)

/** Links scrolling content behind floating Liquid Glass surfaces. */
expect class DayloGlassState

@Composable
expect fun rememberDayloGlassState(): DayloGlassState

/** Place BEFORE `.background(...)` on the content that scrolls behind Liquid Glass. */
expect fun Modifier.dayloGlassSource(state: DayloGlassState): Modifier

/** Liquid Glass finish options. */
enum class DayloGlassStyle { Crystal, Lens, Frosted }

/** Applies Liquid Glass (shader refraction on Android 13+/iOS, frosted fallback on older Android). */
expect fun Modifier.dayloLiquidGlass(
    state: DayloGlassState,
    shape: Shape,
    tint: Color,
    style: DayloGlassStyle = DayloGlassStyle.Frosted,
): Modifier

/** Soft moving northern-lights gradient background. Place `.clip(shape)` before this for rounded corners. */
expect fun Modifier.dayloAurora(colors: List<Color>, background: Color, intensity: Float = 0.45f): Modifier

/** Smooth flowing silk mesh gradient shader background. */
expect fun Modifier.dayloMeshGradient(colors: List<Color>, enabled: Boolean = true): Modifier

/** Tracks pointer/tilt position for 3D tilt and holographic foil sheen. */
expect class DayloTiltState

@Composable
expect fun rememberDayloTiltState(): DayloTiltState

/** Subtle 3D tilt response following touch movement. */
expect fun Modifier.dayloTilt(state: DayloTiltState, subtle: Boolean = true, enabled: Boolean = true): Modifier

/** Foil sheen pattern options mirroring Glint's `FoilPattern`. */
enum class DayloFoilStyle { Prism, Glitter, Rainbow }

/** Holographic foil sheen coupled to [tilt]. */
expect fun Modifier.dayloFoil(
    tilt: DayloTiltState,
    style: DayloFoilStyle = DayloFoilStyle.Prism,
    intensity: Float = 0.38f,
    enabled: Boolean = true,
): Modifier

/** Dissolves content into drifting particles as [progress] goes from `0f` to `1f`. */
expect fun Modifier.dayloDisintegrate(progress: () -> Float): Modifier

/** Smoothly rolls digits when [value] changes (supports Arabic-Indic digits via [format]). */
@Composable
expect fun DayloRollingNumber(
    value: Long,
    style: TextStyle,
    color: Color,
    format: (Long) -> String,
    modifier: Modifier = Modifier,
)

/** Smooth word-by-word streaming text reveal (ideal for AI assistant replies). */
@Composable
expect fun DayloStreamingText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
)

/** Natural human-paced typewriter text reveal (supports Arabic RTL cursor automatically). */
@Composable
expect fun DayloTypewriterText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    playing: Boolean = true,
)

/** Animated colored light travelling around a field border. Do NOT place `.clip(...)` before this. */
expect fun Modifier.dayloGlowBorder(shape: Shape, colors: List<Color>, enabled: Boolean): Modifier

/** Subtle light sweep through text letters (e.g. "Thinking…"). */
expect fun Modifier.dayloTextShine(enabled: Boolean): Modifier

/** Breathing glass orb of light representing the AI Assistant or active focus state. */
@Composable
expect fun DayloAiOrb(
    colors: List<Color>,
    modifier: Modifier = Modifier,
    active: Boolean = false,
)

/** Spring press-scale feedback bound to an [InteractionSource]. Pair with `indication = null`. */
expect fun Modifier.dayloPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
): Modifier

/** Drives refractive ripple shockwave rings radiating across a surface. */
expect class DayloShockwaveState {
    fun trigger()
}

@Composable
expect fun rememberDayloShockwaveState(): DayloShockwaveState

/** Renders a shader shockwave ring radiating over content. Do NOT place `.clip(...)` before this. */
expect fun Modifier.dayloShockwave(state: DayloShockwaveState, enabled: Boolean = true): Modifier

/** Micro-celebration burst when [trigger] flips. Do NOT place `.clip(...)` before this. */
expect fun Modifier.dayloPop(trigger: Boolean, colors: List<Color>): Modifier

/** Gentle horizontal shake when [trigger] changes to a new non-null value. */
expect fun Modifier.dayloShake(trigger: Any?): Modifier

/** Synchronizes shimmer sweeps across child placeholders inside one group. */
@Composable
expect fun DayloShimmerGroup(content: @Composable () -> Unit)

/** Moving light shimmer sweep for loading placeholders. */
expect fun Modifier.dayloShimmer(enabled: Boolean = true): Modifier

/** Rounded skeleton placeholder block. */
expect fun Modifier.dayloSkeleton(shape: Shape, color: Color): Modifier

/** Automatically infers skeleton placeholders from layout while [loading] is true. */
@Composable
expect fun DayloAutoSkeleton(
    loading: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
)

/** Gentle ambient scale breathing motion. */
expect fun Modifier.dayloBreathing(enabled: Boolean = true): Modifier

/** Soft ambient alpha pulse motion. */
expect fun Modifier.dayloPulse(enabled: Boolean = true): Modifier

/** Weightless vertical floating motion. */
expect fun Modifier.dayloFloating(enabled: Boolean = true): Modifier

/** Drives full-screen paper confetti celebrations. */
expect class DayloConfettiState {
    fun celebrate()
    fun burst()
}

@Composable
expect fun rememberDayloConfettiState(): DayloConfettiState

/** Renders confetti particles in front of the screen content. */
expect fun Modifier.dayloConfetti(state: DayloConfettiState): Modifier

/** Calm synchronized Glint shimmer skeleton cards shown while a screen loads. */
@Composable
fun DayloLoadingCards(
    modifier: Modifier = Modifier,
    count: Int = 3,
) {
    val boneColor = Daylo.colors.surfaceAlt
    DayloShimmerGroup {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(count) { index ->
                DayloCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(40.dp).dayloSkeleton(DayloShapes.square, boneColor).dayloShimmer())
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                Modifier
                                    .fillMaxWidth(if (index == 0) 0.55f else 0.72f)
                                    .height(14.dp)
                                    .dayloSkeleton(DayloShapes.pill, boneColor)
                                    .dayloShimmer(),
                            )
                            Box(
                                Modifier
                                    .fillMaxWidth(0.40f)
                                    .height(11.dp)
                                    .dayloSkeleton(DayloShapes.pill, boneColor)
                                    .dayloShimmer(),
                            )
                        }
                    }
                }
            }
        }
    }
}
