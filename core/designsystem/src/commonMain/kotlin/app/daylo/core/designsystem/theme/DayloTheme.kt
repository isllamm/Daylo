package app.daylo.core.designsystem.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/** The color that text and icons use when no color is given. Tiles set it to Ink. */
val LocalDayloContentColor = compositionLocalOf { Color(0xFF111111) }

@Composable
fun DayloTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkDayloColors else LightDayloColors
    val leftToRight = LocalLayoutDirection.current == LayoutDirection.Ltr
    val typography = rememberDayloTypography(tightTracking = leftToRight)
    val selection = remember(colors) {
        TextSelectionColors(handleColor = colors.text, backgroundColor = colors.text.copy(alpha = 0.2f))
    }
    CompositionLocalProvider(
        LocalDayloColors provides colors,
        LocalDayloTypography provides typography,
        LocalDayloContentColor provides colors.text,
        LocalIndication provides PressScaleIndication,
        LocalTextSelectionColors provides selection,
        content = content,
    )
}

/** Short access to the theme: `Daylo.colors.surface`, `Daylo.type.title`, `Daylo.shapes.card`. */
object Daylo {
    val colors: DayloColors
        @Composable @ReadOnlyComposable get() = LocalDayloColors.current

    val type: DayloTypography
        @Composable @ReadOnlyComposable get() = LocalDayloTypography.current

    val shapes: DayloShapes get() = DayloShapes
    val spacing: DayloSpacing get() = DayloSpacing
}

@Composable
fun ProvideContentColor(color: Color, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDayloContentColor provides color, content = content)
}
