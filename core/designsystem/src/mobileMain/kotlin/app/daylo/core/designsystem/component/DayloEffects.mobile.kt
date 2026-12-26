package app.daylo.core.designsystem.component

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import dev.glint.compose.background.AuroraDefaults
import dev.glint.compose.background.MeshGradientSpec
import dev.glint.compose.background.OrbDefaults
import dev.glint.compose.background.aurora
import dev.glint.compose.background.meshGradient
import dev.glint.compose.background.orb
import dev.glint.compose.core.GlintProvider
import dev.glint.compose.interaction.PopDefaults
import dev.glint.compose.interaction.ShockwaveDefaults
import dev.glint.compose.interaction.ShockwaveState
import dev.glint.compose.interaction.pop
import dev.glint.compose.interaction.pressScale
import dev.glint.compose.interaction.rememberShockwaveState
import dev.glint.compose.interaction.shake
import dev.glint.compose.interaction.shockwave
import dev.glint.compose.loading.AutoSkeleton
import dev.glint.compose.loading.ShimmerGroup
import dev.glint.compose.loading.breathing
import dev.glint.compose.loading.floating
import dev.glint.compose.loading.pulse
import dev.glint.compose.loading.shimmer
import dev.glint.compose.loading.skeleton
import dev.glint.compose.particles.ConfettiState
import dev.glint.compose.particles.confetti
import dev.glint.compose.particles.rememberConfettiState
import dev.glint.compose.surface.DisintegrateDefaults
import dev.glint.compose.surface.FoilPattern
import dev.glint.compose.surface.FoilSpec
import dev.glint.compose.surface.GlassState
import dev.glint.compose.surface.GlowDefaults
import dev.glint.compose.surface.LiquidGlassDefaults
import dev.glint.compose.surface.LiquidGlassSpec
import dev.glint.compose.surface.TiltDefaults
import dev.glint.compose.surface.TiltState
import dev.glint.compose.surface.behindGlass
import dev.glint.compose.surface.disintegrate
import dev.glint.compose.surface.foil
import dev.glint.compose.surface.glowBorder
import dev.glint.compose.surface.liquidGlass
import dev.glint.compose.surface.rememberGlassState
import dev.glint.compose.surface.rememberTiltState
import dev.glint.compose.surface.tilt
import dev.glint.compose.text.RollingNumber
import dev.glint.compose.text.RollingNumberDefaults
import dev.glint.compose.text.StreamingText
import dev.glint.compose.text.TypewriterSpec
import dev.glint.compose.text.TypewriterText
import dev.glint.compose.text.textShine
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@Composable
actual fun DayloGlintRoot(content: @Composable () -> Unit) {
    GlintProvider(content = content)
}

@Stable
actual class DayloGlassState internal constructor(internal val glass: GlassState)

@Composable
actual fun rememberDayloGlassState(): DayloGlassState {
    val glass = rememberGlassState()
    return remember(glass) { DayloGlassState(glass) }
}

actual fun Modifier.dayloGlassSource(state: DayloGlassState): Modifier = behindGlass(state.glass)

actual fun Modifier.dayloLiquidGlass(
    state: DayloGlassState,
    shape: Shape,
    tint: Color,
    style: DayloGlassStyle,
): Modifier = composed {
    val spec = remember(tint, style) {
        when (style) {
            DayloGlassStyle.Crystal -> LiquidGlassSpec(
                blur = 1.5.dp,
                rim = 24.dp,
                bend = 40.dp,
                fringe = 0.38f,
                zoom = 1.10f,
                shine = 1.0f,
                tint = tint,
            )
            DayloGlassStyle.Lens -> LiquidGlassSpec(
                blur = 1.dp,
                rim = 26.dp,
                bend = 44.dp,
                fringe = 0.34f,
                zoom = 1.24f,
                shine = 1.0f,
                tint = tint,
            )
            DayloGlassStyle.Frosted -> LiquidGlassDefaults.Frosted.copy(tint = tint, shine = 0.85f)
        }
    }
    liquidGlass(state.glass, shape, spec = spec)
}

actual fun Modifier.dayloAurora(colors: List<Color>, background: Color, intensity: Float): Modifier = composed {
    val spec = remember(colors, background, intensity) {
        AuroraDefaults.Spec.copy(
            colors = colors,
            background = background,
            intensity = intensity,
            softness = 0.35f,
            period = 20.seconds,
        )
    }
    aurora(spec = spec)
}

actual fun Modifier.dayloMeshGradient(colors: List<Color>, enabled: Boolean): Modifier = composed {
    val spec = remember(colors) {
        MeshGradientSpec(
            colors = colors,
            warp = 0.65f,
            grain = 0.08f,
            period = 18.seconds,
        )
    }
    meshGradient(spec = spec, enabled = enabled)
}

@Stable
actual class DayloTiltState internal constructor(internal val tilt: TiltState)

@Composable
actual fun rememberDayloTiltState(): DayloTiltState {
    val state = rememberTiltState()
    return remember(state) { DayloTiltState(state) }
}

actual fun Modifier.dayloTilt(state: DayloTiltState, subtle: Boolean, enabled: Boolean): Modifier =
    tilt(state = state.tilt, spec = if (subtle) TiltDefaults.Subtle else TiltDefaults.Spec, enabled = enabled)

actual fun Modifier.dayloFoil(
    tilt: DayloTiltState,
    style: DayloFoilStyle,
    intensity: Float,
    enabled: Boolean,
): Modifier = composed {
    val pattern = when (style) {
        DayloFoilStyle.Prism -> FoilPattern.Prism
        DayloFoilStyle.Glitter -> FoilPattern.Glitter
        DayloFoilStyle.Rainbow -> FoilPattern.Rainbow
    }
    val spec = remember(pattern, intensity) {
        FoilSpec(pattern = pattern, intensity = intensity, glare = 0.50f)
    }
    foil(tilt = tilt.tilt, spec = spec, enabled = enabled)
}

actual fun Modifier.dayloDisintegrate(progress: () -> Float): Modifier =
    disintegrate(spec = DisintegrateDefaults.Spec, progress = progress)

@Composable
actual fun DayloRollingNumber(
    value: Long,
    style: TextStyle,
    color: Color,
    format: (Long) -> String,
    modifier: Modifier,
) {
    RollingNumber(
        value = value,
        style = style.merge(color = color),
        format = format,
        spec = RollingNumberDefaults.Quick,
        modifier = modifier,
    )
}

@Composable
actual fun DayloStreamingText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier,
) {
    StreamingText(
        text = text,
        style = style.merge(color = color),
        modifier = modifier,
    )
}

@Composable
actual fun DayloTypewriterText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier,
    playing: Boolean,
) {
    val spec = remember {
        TypewriterSpec(
            perCharacter = 38.milliseconds,
            cursor = true,
            keepCursor = false,
        )
    }
    TypewriterText(
        text = text,
        style = style.merge(color = color),
        spec = spec,
        playing = playing,
        modifier = modifier,
    )
}

actual fun Modifier.dayloGlowBorder(shape: Shape, colors: List<Color>, enabled: Boolean): Modifier = composed {
    val spec = remember(colors) {
        GlowDefaults.Spec.copy(
            colors = colors,
            strokeWidth = 2.dp,
            intensity = 0.78f,
        )
    }
    glowBorder(shape = shape, spec = spec, enabled = enabled)
}

actual fun Modifier.dayloTextShine(enabled: Boolean): Modifier = textShine(enabled = enabled)

@Composable
actual fun DayloAiOrb(
    colors: List<Color>,
    modifier: Modifier,
    active: Boolean,
) {
    val spec = remember(colors) {
        OrbDefaults.Spec.copy(colors = colors, glow = 0.65f)
    }
    Box(modifier.orb(level = { if (active) 0.55f else 0.15f }, spec = spec))
}

actual fun Modifier.dayloPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float,
    enabled: Boolean,
): Modifier = pressScale(
    interactionSource = interactionSource,
    pressedScale = pressedScale,
    enabled = enabled,
)

@Stable
actual class DayloShockwaveState internal constructor(internal val shockwave: ShockwaveState) {
    actual fun trigger() {
        shockwave.trigger()
    }
}

@Composable
actual fun rememberDayloShockwaveState(): DayloShockwaveState {
    val state = rememberShockwaveState()
    return remember(state) { DayloShockwaveState(state) }
}

actual fun Modifier.dayloShockwave(state: DayloShockwaveState, enabled: Boolean): Modifier =
    shockwave(spec = ShockwaveDefaults.Spec, enabled = enabled, state = state.shockwave)

actual fun Modifier.dayloPop(trigger: Boolean, colors: List<Color>): Modifier = composed {
    val spec = remember(colors) { PopDefaults.Spec.copy(colors = colors) }
    pop(trigger, spec = spec)
}

actual fun Modifier.dayloShake(trigger: Any?): Modifier = shake(trigger = trigger)

@Composable
actual fun DayloShimmerGroup(content: @Composable () -> Unit) {
    ShimmerGroup(content = content)
}

actual fun Modifier.dayloShimmer(enabled: Boolean): Modifier = shimmer(enabled = enabled)

actual fun Modifier.dayloSkeleton(shape: Shape, color: Color): Modifier = skeleton(shape = shape, color = color)

@Composable
actual fun DayloAutoSkeleton(
    loading: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    AutoSkeleton(loading = loading, modifier = modifier, content = content)
}

actual fun Modifier.dayloBreathing(enabled: Boolean): Modifier =
    breathing(amplitude = 0.035f, enabled = enabled)

actual fun Modifier.dayloPulse(enabled: Boolean): Modifier =
    pulse(minAlpha = 0.45f, enabled = enabled)

actual fun Modifier.dayloFloating(enabled: Boolean): Modifier =
    floating(amplitude = 6.dp, enabled = enabled)

@Stable
actual class DayloConfettiState internal constructor(internal val state: ConfettiState) {
    actual fun celebrate() {
        state.celebrate()
    }

    actual fun burst() {
        state.burst()
    }
}

@Composable
actual fun rememberDayloConfettiState(): DayloConfettiState {
    val state = rememberConfettiState()
    return remember(state) { DayloConfettiState(state) }
}

actual fun Modifier.dayloConfetti(state: DayloConfettiState): Modifier = confetti(state.state)
