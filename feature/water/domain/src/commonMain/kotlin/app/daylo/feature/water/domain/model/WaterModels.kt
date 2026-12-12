package app.daylo.feature.water.domain.model

import kotlin.time.Instant
import kotlinx.datetime.LocalTime

data class WaterEntry(val id: Long, val amountMl: Int, val at: Instant)

/** Defaults: a 2.5 litre goal; reminders are off until the user turns them on. */
data class WaterSettings(
    val goalMl: Int = 2500,
    val remindersOn: Boolean = false,
    val everyMinutes: Int = 120,
    val from: LocalTime = LocalTime(8, 0),
    val until: LocalTime = LocalTime(22, 0),
) {
    companion object {
        val GOAL_RANGE = 500..6000
        const val GOAL_STEP = 250
        val INTERVALS = listOf(60, 90, 120, 180)
    }
}

/** Start and end (not included) of a day on the phone's clock. */
data class DayRange(val start: Instant, val end: Instant)
