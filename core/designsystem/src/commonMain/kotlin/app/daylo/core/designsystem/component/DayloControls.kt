package app.daylo.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.resources.Res
import app.daylo.core.designsystem.resources.ds_decrease
import app.daylo.core.designsystem.resources.ds_increase
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.onAccentColor
import org.jetbrains.compose.resources.stringResource

/** − value + for small whole numbers, such as a water goal or pills per dose. */
@Composable
fun DayloStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    valueText: String,
    modifier: Modifier = Modifier,
    range: IntRange = 0..Int.MAX_VALUE,
    step: Int = 1,
    label: String? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(DayloShapes.input)
            .background(Daylo.colors.surfaceAlt)
            .padding(6.dp)
            .semantics(mergeDescendants = false) { stateDescription = valueText },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DayloIconButton(
            icon = DayloIcons.Minus,
            contentDescription = stringResource(Res.string.ds_decrease) + (label?.let { " $it" } ?: ""),
            onClick = { onValueChange((value - step).coerceIn(range)) },
            color = Daylo.colors.surface,
        )
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            if (label != null) DayloText(label, style = Daylo.type.caption, color = Daylo.colors.textMuted, maxLines = 1)
            DayloText(valueText, style = Daylo.type.heading, maxLines = 1)
        }
        DayloIconButton(
            icon = DayloIcons.Plus,
            contentDescription = stringResource(Res.string.ds_increase) + (label?.let { " $it" } ?: ""),
            onClick = { onValueChange((value + step).coerceIn(range)) },
            color = Daylo.colors.surface,
        )
    }
}

/** An on/off switch drawn in Daylo's style. Use [DayloSwitchRow] for a labelled one. */
@Composable
fun DayloSwitch(checked: Boolean, modifier: Modifier = Modifier, color: Color = Daylo.colors.sage) {
    val track by animateColorAsState(if (checked) color else Daylo.colors.line)
    val offset by animateDpAsState(if (checked) 22.dp else 2.dp)
    Box(
        modifier
            .width(50.dp)
            .height(30.dp)
            .clip(DayloShapes.pill)
            .background(track),
    ) {
        Box(
            Modifier
                .padding(start = offset, top = 2.dp)
                .size(26.dp)
                .clip(DayloShapes.pill)
                .background(Color.White),
        )
    }
}

/** A whole row that turns something on or off. Screen readers hear it as a switch. */
@Composable
fun DayloSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    color: Color = Daylo.colors.sage,
) {
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 56.dp)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            DayloText(title, style = Daylo.type.heading)
            if (subtitle != null) DayloText(subtitle, color = Daylo.colors.textMuted)
        }
        DayloSwitch(checked, color = color)
    }
}

/** A chip you can turn on and off, for picking several things (such as days of the week). */
@Composable
fun DayloToggleChip(
    text: String,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    color: Color = Daylo.colors.sage,
) {
    val background by animateColorAsState(if (selected) color else Daylo.colors.surfaceAlt)
    Box(
        modifier
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = onSelectedChange)
            .size(44.dp)
            .clip(DayloShapes.pill)
            .background(background)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        DayloText(text, style = Daylo.type.label, color = if (selected) color.onAccentColor() else Daylo.colors.text, maxLines = 1)
    }
}
