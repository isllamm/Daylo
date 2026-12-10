package app.daylo.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

object DayloShapes {
    val tile: Shape = RoundedCornerShape(28.dp)
    val card: Shape = RoundedCornerShape(24.dp)
    val input: Shape = RoundedCornerShape(16.dp)
    val square: Shape = RoundedCornerShape(14.dp)
    val chip: Shape = RoundedCornerShape(12.dp)
    val pill: Shape = CircleShape
}

object DayloSpacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** Space between the screen edge and content. */
    val screen = 16.dp
}
