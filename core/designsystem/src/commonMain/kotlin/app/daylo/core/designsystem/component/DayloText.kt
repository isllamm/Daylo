package app.daylo.core.designsystem.component

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.LocalDayloContentColor

@Composable
fun DayloText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Daylo.type.body,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    autoSize: TextAutoSize? = null,
) {
    val resolved = color.takeOrElse { style.color.takeOrElse { LocalDayloContentColor.current } }
    BasicText(
        text = text,
        modifier = modifier,
        style = style.merge(color = resolved, textAlign = textAlign),
        overflow = overflow,
        maxLines = maxLines,
        autoSize = autoSize,
    )
}
