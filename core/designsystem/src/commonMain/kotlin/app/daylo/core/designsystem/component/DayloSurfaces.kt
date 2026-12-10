package app.daylo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.ProvideContentColor

/** Click support that scales the whole thing on press (the indication comes from DayloTheme). */
internal fun Modifier.pressable(onClick: (() -> Unit)?, onClickLabel: String? = null, role: Role = Role.Button): Modifier =
    if (onClick == null) this else clickable(onClickLabel = onClickLabel, role = role, onClick = onClick)

/** A big bright block, as on the Today screen. Text on it is always Ink. */
@Composable
fun DayloTile(
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .pressable(onClick, onClickLabel)
            .clip(DayloShapes.tile)
            .background(color)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ProvideContentColor(DayloPalette.Ink) { content() }
    }
}

/** A plain white (or dark) card for lists and forms. */
@Composable
fun DayloCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .pressable(onClick, onClickLabel)
            .clip(DayloShapes.card)
            .background(Daylo.colors.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

/** A colored rounded square with an icon, used at the start of list rows. */
@Composable
fun DayloIconSquare(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
) {
    Box(
        modifier.size(size).clip(DayloShapes.square).background(color),
        contentAlignment = Alignment.Center,
    ) {
        DayloIcon(icon, contentDescription = null, tint = DayloPalette.Ink, size = iconSize)
    }
}
