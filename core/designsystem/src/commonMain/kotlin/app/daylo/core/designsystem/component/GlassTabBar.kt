package app.daylo.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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
    val Height: Dp = 60.dp
    val Margin: Dp = 14.dp
}

/** How much space scrolling content must leave at the bottom so the floating tab bar never hides it. */
val LocalTabBarInset = staticCompositionLocalOf { 0.dp }

/**
 * Calm 2.0 floating Liquid Glass dock powered by Glint (Android 13+ / iOS shader refraction with
 * automatic frosted fallback on older Android) plus an optional trailing `+` Quick-Add orb.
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
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .height(GlassTabBarDefaults.Height)
                .shadow(
                    elevation = 16.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.14f),
                )
                .dayloLiquidGlass(glass, shape, colors.glassTint)
                .border(1.dp, colors.glassEdge, shape)
                .selectableGroup()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                GlassTab(
                    item = item,
                    selected = index == selectedIndex,
                    onClick = {
                        haptics.tick()
                        onSelect(index)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (onQuickAdd != null) {
            Box(
                Modifier
                    .size(GlassTabBarDefaults.Height)
                    .shadow(
                        elevation = 16.dp,
                        shape = DayloShapes.pill,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.16f),
                        spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.16f),
                    )
                    .clip(DayloShapes.pill)
                    .background(colors.button)
                    .clickable(role = Role.Button) {
                        haptics.confirm()
                        onQuickAdd()
                    },
                contentAlignment = Alignment.Center,
            ) {
                DayloIcon(DayloIcons.Plus, contentDescription = quickAddContentDescription, tint = colors.onButton, size = 24.dp)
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
    val selectedBg by animateColorAsState(if (selected) colors.surface else Color.Transparent)
    val selectedBorder by animateColorAsState(if (selected) colors.line else Color.Transparent)
    val content by animateColorAsState(
        when {
            selected -> item.color ?: colors.text
            else -> colors.textMuted
        },
    )
    Column(
        modifier
            .fillMaxHeight()
            .clip(DayloShapes.pill)
            .background(selectedBg)
            .border(1.dp, selectedBorder, DayloShapes.pill)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        DayloIcon(item.icon, contentDescription = null, tint = content, size = 19.dp)
        DayloText(
            text = item.label,
            style = Daylo.type.caption.merge(fontSize = 10.sp, lineHeight = 12.sp),
            color = content,
            maxLines = 1,
        )
    }
}
