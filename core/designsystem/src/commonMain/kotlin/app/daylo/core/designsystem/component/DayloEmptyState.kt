package app.daylo.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.theme.Daylo

/** What a screen shows before there is any data: one icon, one line, one hint, maybe one button. */
@Composable
fun DayloEmptyState(
    icon: ImageVector,
    color: Color,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DayloIconSquare(icon, color, modifier = Modifier.dayloFloating(), size = 72.dp, iconSize = 34.dp)
        Spacer(Modifier.height(8.dp))
        DayloText(title, style = Daylo.type.heading, textAlign = TextAlign.Center)
        DayloText(body, color = Daylo.colors.textMuted, textAlign = TextAlign.Center)
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(8.dp))
            DayloPillButton(actionText, onAction)
        }
    }
}
