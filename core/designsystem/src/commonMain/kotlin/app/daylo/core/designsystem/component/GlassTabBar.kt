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
 * Pure Glint Liquid Glass floating dock with Crystal refraction, a translucent sliding active
 * glass capsule, and a matching circular Liquid Glass Lens quick-add button.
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
    val glassTint = Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.14f)
    val safeSelected = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))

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
                    elevation = 6.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.22f else 0.07f),
                    spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.22f else 0.07f),
                )
                .dayloLiquidGlass(glass, shape, glassTint, style = DayloGlassStyle.Crystal)
                .padding(5.dp),
        ) {
            val count = items.size.coerceAtLeast(1)
            val slotWidth = maxWidth / count
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * safeSelected,
                animationSpec = spring(dampingRatio = 0.74f, stiffness = 360f),
            )
            // Translucent glass capsule behind the active tab.
            Box(
                Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(DayloShapes.pill)
                    .background(Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.46f))
                    .border(
                        0.75.dp,
                        Color.White.copy(alpha = if (colors.isDark) 0.22f else 0.72f),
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
            val fabInteraction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .size(GlassTabBarDefaults.Height)
                    .dayloPressScale(fabInteraction, pressedScale = 0.90f)
                    .dayloLiquidGlass(glass, DayloShapes.pill, glassTint, style = DayloGlassStyle.Lens)
                    .clickable(
                        interactionSource = fabInteraction,
                        indication = null,
                        role = Role.Button,
                    ) {
                        haptics.confirm()
                        onQuickAdd()
                    },
                contentAlignment = Alignment.Center,
            ) {
                DayloIcon(
                    DayloIcons.Plus,
                    contentDescription = quickAddContentDescription,
                    tint = colors.text,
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
            else -> colors.text.copy(alpha = if (colors.isDark) 0.72f else 0.68f)
        },
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.10f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
    )
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxHeight()
            .dayloPressScale(interactionSource, pressedScale = 0.92f)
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
