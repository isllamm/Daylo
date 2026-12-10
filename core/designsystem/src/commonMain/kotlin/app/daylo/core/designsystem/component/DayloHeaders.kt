package app.daylo.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.daylo.core.designsystem.resources.Res
import app.daylo.core.designsystem.resources.ds_back
import app.daylo.core.designsystem.theme.Daylo
import org.jetbrains.compose.resources.stringResource

/** The big title at the top of a tab, with an optional small line above it (such as the date). */
@Composable
fun DayloScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            if (overline != null) DayloText(overline, style = Daylo.type.label, color = Daylo.colors.textMuted)
            DayloText(title, style = Daylo.type.title, modifier = Modifier.semantics { heading() })
        }
        trailing?.invoke()
    }
}

/** The top of a pushed screen: a back button, a title and an optional action at the end. The arrow flips in Arabic. */
@Composable
fun DayloTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DayloIconButton(DayloIcons.Back, stringResource(Res.string.ds_back), onBack)
        DayloText(
            title,
            style = Daylo.type.heading.merge(fontSize = 20.sp),
            maxLines = 1,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.invoke()
    }
}

/** A small muted title above a group of things. */
@Composable
fun DayloSectionLabel(text: String, modifier: Modifier = Modifier) {
    DayloText(
        text,
        style = Daylo.type.label,
        color = Daylo.colors.textMuted,
        modifier = modifier.padding(top = 8.dp).semantics { heading() },
    )
}
