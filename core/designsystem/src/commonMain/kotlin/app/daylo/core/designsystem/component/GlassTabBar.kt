package app.daylo.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloShapes
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/** Links the content behind the tab bar to the glass, so the glass can bend and blur it. */
@Stable
class DayloGlassState internal constructor(internal val haze: HazeState)

@Composable
fun rememberDayloGlassState(): DayloGlassState {
    val haze = rememberHazeState()
    return remember(haze) { DayloGlassState(haze) }
}

/** Put this on the content that scrolls under the glass tab bar. */
fun Modifier.dayloGlassSource(state: DayloGlassState): Modifier = hazeSource(state.haze)

/** [color] null means the solid black/white button color (used by Today). */
@Immutable
data class GlassTabItem(val label: String, val icon: ImageVector, val color: Color?)

object GlassTabBarDefaults {
    val Height: Dp = 64.dp
    val Margin: Dp = 14.dp
}

/** How much space scrolling content must leave at the bottom so the floating tab bar never hides it. */
val LocalTabBarInset = staticCompositionLocalOf { 0.dp }

/**
 * The floating liquid glass tab bar. Haze draws real refraction where the phone supports it
 * and falls back to a frosted look (older Android, "Reduce transparency" turned on).
 */
@Composable
fun GlassTabBar(
    items: List<GlassTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    glass: DayloGlassState,
    modifier: Modifier = Modifier,
) {
    val colors = Daylo.colors
    val shape = RoundedCornerShape(GlassTabBarDefaults.Height / 2)
    val style = remember(colors) {
        GlassStyle.regular.then {
            shape(RoundedCornerShape(32.dp))
            tint(colors.glassTint)
            fallbackColor(colors.surface)
        }
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(GlassTabBarDefaults.Height)
            .shadow(18.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.18f))
            .hazeGlass(HazeInput.Sources(glass.haze), style)
            .selectableGroup()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, item ->
            GlassTab(item, selected = index == selectedIndex, onClick = { onSelect(index) })
        }
    }
}

@Composable
private fun GlassTab(item: GlassTabItem, selected: Boolean, onClick: () -> Unit) {
    val colors = Daylo.colors
    val selectedBackground = item.color ?: colors.button
    val selectedContent = if (item.color != null) DayloPalette.Ink else colors.onButton
    val background by animateColorAsState(if (selected) selectedBackground else Color.Transparent)
    val content by animateColorAsState(if (selected) selectedContent else colors.text)
    Row(
        Modifier
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .animateContentSize()
            .height(48.dp)
            .defaultMinSize(minWidth = 48.dp)
            .clip(DayloShapes.pill)
            .background(background)
            .padding(horizontal = if (selected) 16.dp else 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DayloIcon(item.icon, contentDescription = if (selected) null else item.label, tint = content)
        if (selected) {
            DayloText(item.label, style = Daylo.type.label.merge(fontSize = 14.sp), color = content, maxLines = 1)
        }
    }
}
