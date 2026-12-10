package app.daylo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.ProvideContentColor

/**
 * A pill button. With no [color] it is the solid black (white in dark mode) main button.
 * With a [color] it is a bright button with Ink text.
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
    val background = color ?: Daylo.colors.button
    val content = if (color == null) Daylo.colors.onButton else DayloPalette.Ink
    Row(
        modifier
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .height(if (compact) 40.dp else 48.dp)
            .clip(DayloShapes.pill)
            .background(background)
            .padding(horizontal = if (compact) 16.dp else 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProvideContentColor(content) {
            if (icon != null) DayloIcon(icon, contentDescription = null, size = 20.dp)
            DayloText(text, style = if (compact) Daylo.type.label else Daylo.type.label.merge(fontSize = Daylo.type.body.fontSize), maxLines = 1)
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
    Box(
        modifier
            .clickable(role = Role.Button, onClick = onClick)
            .size(56.dp)
            .shadow(10.dp, DayloShapes.pill, clip = false)
            .clip(DayloShapes.pill)
            .background(Daylo.colors.button),
        contentAlignment = Alignment.Center,
    ) {
        DayloIcon(DayloIcons.Plus, contentDescription, tint = Daylo.colors.onButton, size = 26.dp)
    }
}

/** A round icon-only button, such as Back or Settings. */
@Composable
fun DayloIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Daylo.colors.surface,
) {
    Box(
        modifier
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(48.dp, 48.dp)
            .clip(DayloShapes.pill)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        DayloIcon(icon, contentDescription)
    }
}
