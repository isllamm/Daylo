package app.daylo.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import app.daylo.core.designsystem.resources.Res
import app.daylo.core.designsystem.resources.readex_pro
import org.jetbrains.compose.resources.Font

@Immutable
data class DayloTypography(
    /** Big hero numbers and totals (uses tabular numerals so ticking digits never jitter). */
    val display: TextStyle,
    /** Screen titles. */
    val title: TextStyle,
    val heading: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
)

/** Forces equal-width numerals for countdowns, clocks, and money readouts. */
val TextStyle.tabular: TextStyle get() = merge(fontFeatureSettings = "tnum")

/**
 * Readex Pro is one variable font file that covers English and Arabic.
 * Each weight below picks a point on its weight axis.
 * Arabic letters must not be spaced apart, so tracking is only used for left-to-right text.
 */
@Composable
internal fun rememberDayloTypography(tightTracking: Boolean): DayloTypography {
    val family = FontFamily(
        Font(Res.font.readex_pro, FontWeight.Normal),
        Font(Res.font.readex_pro, FontWeight.Medium),
        Font(Res.font.readex_pro, FontWeight.SemiBold),
        Font(Res.font.readex_pro, FontWeight.Bold),
    )
    return remember(family, tightTracking) {
        fun tracking(value: Double): TextUnit = if (tightTracking) value.sp else 0.sp
        DayloTypography(
            display = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                lineHeight = 42.sp,
                letterSpacing = tracking(-1.0),
                fontFeatureSettings = "tnum",
            ),
            title = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.SemiBold,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                letterSpacing = tracking(-0.6),
            ),
            heading = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                letterSpacing = tracking(-0.15),
            ),
            body = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            ),
            label = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            ),
            caption = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            ),
        )
    }
}

internal val LocalDayloTypography = staticCompositionLocalOf<DayloTypography> {
    error("Wrap your UI in DayloTheme")
}
