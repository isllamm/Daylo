package app.daylo.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloShapes

/** A rounded bar that fills from the start side (right side in Arabic). */
@Composable
fun DayloProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = DayloPalette.Ink,
    trackColor: Color = color.copy(alpha = 0.18f),
    height: Dp = 10.dp,
) {
    val value by animateFloatAsState(progress.coerceIn(0f, 1f))
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .progressSemantics(value)
            .clip(DayloShapes.pill)
            .background(trackColor),
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(value).clip(DayloShapes.pill).background(color))
    }
}

/** A ring that fills clockwise from the top, with anything (a number) in the middle. */
@Composable
fun DayloProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    stroke: Dp = 12.dp,
    trackColor: Color = color.copy(alpha = 0.25f),
    content: @Composable BoxScope.() -> Unit = {},
) {
    val value by animateFloatAsState(progress.coerceIn(0f, 1f))
    Box(modifier.size(size).progressSemantics(value), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val width = stroke.toPx()
            val arcTopLeft = Offset(width / 2, width / 2)
            val arcSize = Size(this.size.width - width, this.size.height - width)
            drawArc(trackColor, 0f, 360f, useCenter = false, topLeft = arcTopLeft, size = arcSize, style = Stroke(width))
            if (value > 0f) {
                drawArc(
                    color, -90f, 360f * value, useCenter = false, topLeft = arcTopLeft, size = arcSize,
                    style = Stroke(width, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}
