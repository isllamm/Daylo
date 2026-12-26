package app.daylo.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.onAccentColor

/** Pick one of a few options, such as Theme: System / Light / Dark. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> DayloSegments(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val background by animateColorAsState(if (isSelected) Daylo.colors.button else Daylo.colors.surfaceAlt)
            val content by animateColorAsState(if (isSelected) Daylo.colors.onButton else Daylo.colors.text)
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .dayloPressScale(interactionSource, pressedScale = 0.95f)
                    .selectable(
                        selected = isSelected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    )
                    .height(40.dp)
                    .clip(DayloShapes.pill)
                    .background(background)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                DayloText(label(option), style = Daylo.type.label, color = content, maxLines = 1)
            }
        }
    }
}

/** A calm tinted label badge, such as "Refill soon" or "Done". */
@Composable
fun DayloChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val colors = Daylo.colors
    val isNeutral = color == DayloPalette.White || color == colors.surfaceAlt || color == colors.surface
    val background = if (isNeutral) colors.surfaceAlt else color.copy(alpha = if (colors.isDark) 0.20f else 0.14f)
    val borderColor = if (isNeutral) colors.line else color.copy(alpha = 0.28f)
    val textColor = if (isNeutral) colors.text else color
    Box(
        modifier
            .clip(DayloShapes.chip)
            .background(background)
            .border(1.dp, borderColor, DayloShapes.chip)
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        DayloText(text, style = Daylo.type.caption, color = textColor, maxLines = 1)
    }
}

/**
 * A pill you pick one of (a category, a cycle). Unpicked chips show a dot in [color];
 * the picked one fills with it using luminance-aware text color.
 */
@Composable
fun DayloChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Daylo.colors.button,
    showDot: Boolean = true,
) {
    val background by animateColorAsState(if (selected) color else Daylo.colors.surfaceAlt)
    val textColor = if (selected) color.onAccentColor() else Daylo.colors.text
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier
            .dayloPressScale(interactionSource, pressedScale = 0.95f)
            .heightIn(min = 40.dp)
            .clip(DayloShapes.pill)
            .background(background)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showDot && !selected) Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        DayloText(
            text = text,
            style = Daylo.type.label,
            color = textColor,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 13.sp, stepSize = 0.5.sp),
        )
    }
}

/** One destination pill in a single-row [DayloSectionRail]. */
@Immutable
data class DayloRailItem<T>(
    val value: T,
    val label: String,
    val icon: ImageVector,
    val color: Color,
)

/**
 * Unified single-row horizontally scrollable icon+label section switcher powered by Glint
 * (`dayloGlowBorder`, `dayloPop`, and `dayloPressScale`). Labels never clip or wrap.
 */
@Composable
fun <T> DayloSectionRail(
    items: List<DayloRailItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Daylo.colors
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val isSelected = item.value == selected
            val bg by animateColorAsState(if (isSelected) item.color else colors.surface)
            val content by animateColorAsState(if (isSelected) item.color.onAccentColor() else colors.text)
            val iconTint by animateColorAsState(if (isSelected) item.color.onAccentColor() else item.color)
            val borderColor by animateColorAsState(if (isSelected) item.color else colors.line)
            val interactionSource = remember { MutableInteractionSource() }
            Row(
                Modifier
                    .dayloGlowBorder(
                        shape = DayloShapes.pill,
                        colors = listOf(item.color, item.color.copy(alpha = 0.45f)),
                        enabled = isSelected,
                    )
                    .dayloPop(isSelected, listOf(item.color, colors.sage))
                    .dayloPressScale(interactionSource, pressedScale = 0.94f)
                    .heightIn(min = 40.dp)
                    .clip(DayloShapes.pill)
                    .background(bg)
                    .border(1.dp, borderColor, DayloShapes.pill)
                    .selectable(
                        selected = isSelected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(item.value) },
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DayloIcon(item.icon, contentDescription = null, tint = iconTint, size = 16.dp)
                DayloText(
                    text = item.label,
                    style = Daylo.type.label,
                    color = content,
                    maxLines = 1,
                )
            }
        }
    }
}
