package app.daylo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.theme.Daylo

/** Five natural sky moods anchored to the daily prayer rhythm. */
enum class SkyPeriod {
    Fajr,
    Dhuhr,
    Asr,
    Maghrib,
    Isha;

    companion object {
        fun fromHour(hour: Int): SkyPeriod = when (hour) {
            in 4..6 -> Fajr
            in 7..13 -> Dhuhr
            in 14..16 -> Asr
            in 17..19 -> Maghrib
            else -> Isha
        }
    }
}

/**
 * Calm ambient Aurora wash drawn at the top behind content, powered by Glint on Android/iOS
 * and fading smoothly into the canvas background.
 */
@Composable
fun DayloSkyBackdrop(
    period: SkyPeriod,
    modifier: Modifier = Modifier,
) {
    val bg = Daylo.colors.background
    val isDark = Daylo.colors.isDark
    val palette = remember(period, isDark) { skyColors(period, isDark) }
    val intensity = if (isDark) 0.50f else 0.34f
    Box(
        modifier
            .fillMaxWidth()
            .height(260.dp),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .dayloAurora(colors = palette, background = bg, intensity = intensity),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to bg.copy(alpha = 0.35f),
                        1f to bg,
                    ),
                ),
        )
    }
}

private fun skyColors(period: SkyPeriod, isDark: Boolean): List<Color> = when (period) {
    SkyPeriod.Fajr -> if (isDark) {
        listOf(Color(0xFF2E5C9E), Color(0xFF1E3A64), Color(0xFF3CC89E))
    } else {
        listOf(Color(0xFF7CA7DA), Color(0xFFB7CFE8), Color(0xFF8FD4C0))
    }
    SkyPeriod.Dhuhr -> if (isDark) {
        listOf(Color(0xFF1F8A6B), Color(0xFF1B4F45), Color(0xFF5EA8F0))
    } else {
        listOf(Color(0xFF7AC4AD), Color(0xFFE9D8AD), Color(0xFF9AC5EB))
    }
    SkyPeriod.Asr -> if (isDark) {
        listOf(Color(0xFFB8792A), Color(0xFF4F3718), Color(0xFF3CC89E))
    } else {
        listOf(Color(0xFFE3BE82), Color(0xFFEDE0C2), Color(0xFF99CBB9))
    }
    SkyPeriod.Maghrib -> if (isDark) {
        listOf(Color(0xFFC85B32), Color(0xFF6B3E80), Color(0xFFEC9A49))
    } else {
        listOf(Color(0xFFE5A482), Color(0xFFD2B4DE), Color(0xFFF0CB96))
    }
    SkyPeriod.Isha -> if (isDark) {
        listOf(Color(0xFF4C46A0), Color(0xFF1D2242), Color(0xFF3CC89E))
    } else {
        listOf(Color(0xFF9EA2D8), Color(0xFFC8C5E8), Color(0xFF9ED0C2))
    }
}
