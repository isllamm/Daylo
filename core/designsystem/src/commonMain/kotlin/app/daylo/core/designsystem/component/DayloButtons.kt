package app.daylo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.ProvideContentColor
import app.daylo.core.designsystem.theme.onAccentColor

/**
 * A pill button. With no [color] it uses the primary button color.
 * With a surface color (`surface` / `surfaceAlt`) it uses normal text color;
 * otherwise it selects a luminance-aware foreground automatically.
 */
@Composable
fun DayloPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    compact: Boolean = false,
) {
    val colors = Daylo.colors
    val background = color ?: colors.button
    val content = when (color) {
        null -> colors.onButton
        colors.surfaceAlt, colors.surface -> colors.text
        else -> color.onAccentColor()
    }
    val interactionSource = remember { MutableInteractionSource() }
    val textSize = if (compact) 13.sp else 14.sp
    Row(
        modifier
            .dayloPressScale(interactionSource, pressedScale = 0.95f, enabled = enabled)
            .clickable(interactionSource = interactionSource, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .heightIn(min = if (compact) 38.dp else 46.dp)
            .clip(DayloShapes.pill)
            .background(background)
            .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProvideContentColor(content) {
            if (icon != null) DayloIcon(icon, contentDescription = null, size = if (compact) 16.dp else 18.dp)
            DayloText(
                text = text,
                style = Daylo.type.label.merge(fontSize = textSize, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = textSize, stepSize = 0.5.sp),
            )
        }
    }
}

/** The round "+" button that opens the add sheet. */
@Composable
fun DayloAddButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier
            .dayloPressScale(interactionSource, pressedScale = 0.92f)
            .dayloBreathing()
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .size(56.dp)
            .shadow(10.dp, DayloShapes.pill, clip = false)
            .clip(DayloShapes.pill)
            .background(Daylo.colors.button),
        contentAlignment = Alignment.Center,
    ) {
        DayloIcon(DayloIcons.Plus, contentDescription, tint = Daylo.colors.onButton, size = 26.dp)
    }
}

/** A round icon-only button, such as Back or Settings, framed with a calm hairline border. */
@Composable
fun DayloIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Daylo.colors.surface,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier
            .dayloPressScale(interactionSource, pressedScale = 0.92f)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .defaultMinSize(48.dp, 48.dp)
            .clip(DayloShapes.pill)
            .background(color)
            .border(1.dp, Daylo.colors.line, DayloShapes.pill),
        contentAlignment = Alignment.Center,
    ) {
        DayloIcon(icon, contentDescription)
    }
}
