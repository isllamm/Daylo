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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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

/**
 * Spend velocity line comparing cumulative spending against a linear ideal budget pace (dashed).
 * Values are strictly integer [Long] piasters (no floating-point money types).
 */
@Composable
fun DayloVelocityChart(
    dailyCumulative: List<Long>,
    budgetCapPiasters: Long,
    totalDays: Int,
    color: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = 84.dp,
) {
    val lineColor = Daylo.colors.line
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val safeTotalDays = totalDays.coerceAtLeast(2)
        val maxY = maxOf(budgetCapPiasters, dailyCumulative.maxOrNull() ?: 0L, 1L)
        val pad = 6.dp.toPx()
        val w = (size.width - pad * 2).coerceAtLeast(1f)
        val h = (size.height - pad * 2).coerceAtLeast(1f)

        fun xFor(dayIndex: Int): Float {
            val fraction = dayIndex.toFloat() / (safeTotalDays - 1).toFloat()
            val norm = if (rtl) 1f - fraction else fraction
            return pad + norm * w
        }

        fun yFor(value: Long): Float {
            val ratio = (value.toDouble() / maxY.toDouble()).toFloat().coerceIn(0f, 1f)
            return pad + h * (1f - ratio)
        }

        // Dashed ideal linear pace
        drawLine(
            color = lineColor,
            start = Offset(xFor(0), yFor(0L)),
            end = Offset(xFor(safeTotalDays - 1), yFor(budgetCapPiasters)),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            cap = StrokeCap.Round,
        )

        if (dailyCumulative.isEmpty()) return@Canvas
        val path = Path()
        dailyCumulative.forEachIndexed { index, value ->
            val x = xFor(index.coerceAtMost(safeTotalDays - 1))
            val y = yFor(value)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        val lastIdx = dailyCumulative.lastIndex.coerceAtMost(safeTotalDays - 1)
        drawCircle(
            color = color,
            radius = 5.dp.toPx(),
            center = Offset(xFor(lastIdx), yFor(dailyCumulative.last())),
        )
    }
}
