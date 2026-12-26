package app.daylo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.ProvideContentColor

/** Click support powered by Glint's spring `pressScale` modifier. */
@Composable
internal fun Modifier.pressable(onClick: (() -> Unit)?, onClickLabel: String? = null, role: Role = Role.Button): Modifier {
    if (onClick == null) return this
    val interactionSource = remember { MutableInteractionSource() }
    return this
        .dayloPressScale(interactionSource, pressedScale = 0.98f)
        .clickable(interactionSource = interactionSource, indication = null, onClickLabel = onClickLabel, role = role, onClick = onClick)
}

/**
 * Calm editorial tinted surface block (replaces the old full-bleed neon slabs).
 * Text inside uses [Daylo.colors.text] for high contrast in both light and dark modes.
 */
@Composable
fun DayloTile(
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Daylo.colors
    val tintAlpha = if (colors.isDark) 0.18f else 0.12f
    val borderColor = color.copy(alpha = if (colors.isDark) 0.30f else 0.24f)
    Column(
        modifier
            .fillMaxWidth()
            .pressable(onClick, onClickLabel)
            .clip(DayloShapes.tile)
            .background(colors.surface)
            .background(
                Brush.verticalGradient(
                    0f to color.copy(alpha = tintAlpha),
                    0.78f to Color.Transparent,
                ),
            )
            .border(1.dp, borderColor, DayloShapes.tile)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ProvideContentColor(colors.text) { content() }
    }
}

/** A calm bordered surface card for lists and forms. */
@Composable
fun DayloCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Daylo.colors
    Column(
        modifier
            .fillMaxWidth()
            .pressable(onClick, onClickLabel)
            .clip(DayloShapes.card)
            .background(colors.surface)
            .border(1.dp, colors.line, DayloShapes.card)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

/** A softly tinted rounded icon badge with matching accent icon. */
@Composable
fun DayloIconSquare(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
) {
    val isDark = Daylo.colors.isDark
    val fill = color.copy(alpha = if (isDark) 0.18f else 0.13f)
    val border = color.copy(alpha = 0.22f)
    Box(
        modifier
            .size(size)
            .clip(DayloShapes.square)
            .background(fill)
            .border(1.dp, border, DayloShapes.square),
        contentAlignment = Alignment.Center,
    ) {
        DayloIcon(icon, contentDescription = null, tint = color, size = iconSize)
    }
}
