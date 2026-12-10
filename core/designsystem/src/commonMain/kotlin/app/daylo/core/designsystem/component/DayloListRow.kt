package app.daylo.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.theme.Daylo

/** One line in a card list: optional icon, title, optional subtitle, optional trailing thing. */
@Composable
fun DayloListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    showDivider: Boolean = false,
) {
    val lineColor = Daylo.colors.line
    Row(
        modifier
            .fillMaxWidth()
            .pressable(onClick)
            .then(
                if (showDivider) {
                    Modifier.drawBehind { drawLine(lineColor, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
                } else {
                    Modifier
                },
            )
            .heightIn(min = 60.dp)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            DayloText(title, style = Daylo.type.heading, maxLines = 2)
            if (subtitle != null) DayloText(subtitle, color = Daylo.colors.textMuted, maxLines = 2)
        }
        trailing?.invoke()
    }
}
