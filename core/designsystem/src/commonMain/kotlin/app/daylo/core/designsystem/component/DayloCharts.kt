package app.daylo.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloShapes

/** One part of a [DayloStackedBar]: its size relative to the others, and its color. */
data class DayloBarPart(val value: Float, val color: Color)

/** One bar split into colored parts by size, such as spending by category. */
@Composable
fun DayloStackedBar(
    parts: List<DayloBarPart>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
) {
    val total = parts.sumOf { it.value.toDouble() }.toFloat()
    Row(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(DayloShapes.pill)
            .background(Daylo.colors.surfaceAlt)
            .semantics { this.contentDescription = contentDescription },
    ) {
        if (total > 0f) {
            parts.filter { it.value > 0f }.forEach { part ->
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .weight(part.value / total)
                        .fillMaxHeight()
                        .background(part.color),
                )
            }
        }
    }
}

/**
 * Simple vertical bars, one per value (for example one per day of the month), drawn in reading order.
 * [highlight] gets [highlightColor]; empty values show a small stub so the days stay visible.
 */
@Composable
fun DayloBarChart(
    values: List<Long>,
    color: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    highlight: Int? = null,
    highlightColor: Color = Daylo.colors.text,
    height: Dp = 96.dp,
) {
    val max = values.maxOrNull()?.takeIf { it > 0 } ?: 1L
    val stubColor = Daylo.colors.surfaceAlt
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .semantics { this.contentDescription = contentDescription },
    ) {
        if (values.isEmpty()) return@Canvas
        val slot = size.width / values.size
        val barWidth = (slot * 0.62f).coerceAtLeast(2f)
        val radius = CornerRadius(barWidth / 2, barWidth / 2)
        val stub = barWidth
        values.forEachIndexed { index, value ->
            val position = if (rtl) values.lastIndex - index else index
            val left = position * slot + (slot - barWidth) / 2
            val barHeight = if (value <= 0) stub else (size.height * value / max).coerceAtLeast(stub)
            val fill = when {
                value <= 0 -> stubColor
                index == highlight -> highlightColor
                else -> color
            }
            drawRoundRect(fill, topLeft = Offset(left, size.height - barHeight), size = Size(barWidth, barHeight), cornerRadius = radius)
        }
    }
}
