package app.daylo.feature.today

import kotlinx.datetime.LocalDate

data class TodayState(
    val greeting: Greeting = Greeting.Morning,
    val date: LocalDate? = null,
)

enum class Greeting {
    Morning, Afternoon, Evening, Night;

    companion object {
        fun forHour(hour: Int): Greeting = when (hour) {
            in 5..11 -> Morning
            in 12..16 -> Afternoon
            in 17..21 -> Evening
            else -> Night
        }
    }
}

sealed interface TodayIntent {
    /** Read the clock again (on start and when the screen comes back). */
    data object Refresh : TodayIntent
    data object OpenSettings : TodayIntent
}

sealed interface TodayEffect {
    data object OpenSettings : TodayEffect
}
