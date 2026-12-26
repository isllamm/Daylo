package app.daylo.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.rememberDayloHaptics

/** [color] null uses the theme's normal foreground color when selected (used by Now). */
@Immutable
data class GlassTabItem(val label: String, val icon: ImageVector, val color: Color?)

object GlassTabBarDefaults {
    val Height: Dp = 64.dp
    val Margin: Dp = 14.dp
}

/** How much space scrolling content must leave at the bottom so the floating tab bar never hides it. */
val LocalTabBarInset = staticCompositionLocalOf { 0.dp }

/**
 * Flagship Glint Liquid Glass dock with Crystal shader refraction, a spring-sliding glowing
 * active pill indicator, icon micro-pops, and a four-pillar glowing Quick-Add orb.
 */
@Composable
fun GlassTabBar(
    items: List<GlassTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    glass: DayloGlassState,
    modifier: Modifier = Modifier,
    onQuickAdd: (() -> Unit)? = null,
    quickAddContentDescription: String = "",
) {
    val colors = Daylo.colors
    val haptics = rememberDayloHaptics()
    val shape = RoundedCornerShape(GlassTabBarDefaults.Height / 2)
    val dockTint = if (colors.isDark) {
        colors.surface.copy(alpha = 0.44f)
    } else {
        colors.surface.copy(alpha = 0.36f)
    }
    val safeSelected = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val activeColor by animateColorAsState(items.getOrNull(safeSelected)?.color ?: colors.sage)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .height(GlassTabBarDefaults.Height)
                .shadow(
                    elevation = 18.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.14f),
                )
                .dayloLiquidGlass(glass, shape, dockTint, style = DayloGlassStyle.Crystal)
                .border(1.dp, colors.glassEdge, shape)
                .padding(5.dp),
        ) {
            val count = items.size.coerceAtLeast(1)
            val slotWidth = maxWidth / count
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * safeSelected,
                animationSpec = spring(dampingRatio = 0.74f, stiffness = 360f),
            )
            // Sliding glowing pill indicator behind tabs. NO .clip before .dayloGlowBorder.
            Box(
                Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .dayloGlowBorder(
                        shape = DayloShapes.pill,
                        colors = listOf(activeColor, colors.glassHighlight, activeColor),
                        enabled = true,
                    )
                    .clip(DayloShapes.pill)
                    .background(
                        if (colors.isDark) Color.White.copy(alpha = 0.14f) else colors.surface.copy(alpha = 0.86f),
                    )
                    .border(
                        1.dp,
                        activeColor.copy(alpha = if (colors.isDark) 0.36f else 0.24f),
                        DayloShapes.pill,
                    ),
            )
            Row(
                Modifier.fillMaxSize().selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    GlassTab(
                        item = item,
                        selected = index == safeSelected,
                        onClick = {
                            haptics.tick()
                            onSelect(index)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (onQuickAdd != null) {
            val quickAddWave = rememberDayloShockwaveState()
            val orbInteraction = remember { MutableInteractionSource() }
            val orbColors = remember(colors.sage, colors.amber, colors.cobalt, colors.iris) {
                listOf(colors.sage, colors.amber, colors.cobalt, colors.iris)
            }
            Box(
                Modifier
                    .size(GlassTabBarDefaults.Height)
                    .dayloPressScale(orbInteraction, pressedScale = 0.88f)
                    .dayloBreathing()
                    .dayloShockwave(quickAddWave)
                    .dayloGlowBorder(shape = DayloShapes.pill, colors = orbColors, enabled = true)
                    .shadow(
                        elevation = 16.dp,
                        shape = DayloShapes.pill,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.44f else 0.16f),
                        spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.44f else 0.16f),
                    )
                    .clip(DayloShapes.pill)
                    .clickable(
                        interactionSource = orbInteraction,
                        indication = null,
                        role = Role.Button,
                    ) {
                        quickAddWave.trigger()
                        haptics.confirm()
                        onQuickAdd()
                    },
                contentAlignment = Alignment.Center,
            ) {
                DayloAiOrb(
                    colors = orbColors,
                    modifier = Modifier.fillMaxSize(),
                    active = true,
                )
                Box(Modifier.fillMaxSize().background(colors.button.copy(alpha = 0.86f)))
                DayloIcon(
                    DayloIcons.Plus,
                    contentDescription = quickAddContentDescription,
                    tint = colors.onButton,
                    size = 24.dp,
                )
            }
        }
    }
}

@Composable
private fun GlassTab(
    item: GlassTabItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Daylo.colors
    val content by animateColorAsState(
        when {
            selected -> item.color ?: colors.text
            else -> colors.textMuted
        },
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
    )
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxHeight()
            .dayloPop(selected, listOf(item.color ?: colors.sage, colors.amber))
            .dayloPressScale(interactionSource, pressedScale = 0.90f)
            .clip(DayloShapes.pill)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        DayloIcon(
            item.icon,
            contentDescription = null,
            tint = content,
            size = 20.dp,
            modifier = Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            },
        )
        DayloText(
            text = item.label,
            style = Daylo.type.caption.merge(fontSize = 11.sp, lineHeight = 13.sp),
            color = content,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 11.sp, stepSize = 0.5.sp),
        )
    }
}
