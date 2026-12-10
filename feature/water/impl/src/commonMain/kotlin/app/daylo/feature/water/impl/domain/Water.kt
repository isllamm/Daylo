package app.daylo.feature.water.impl.domain

import app.daylo.core.common.AppClock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus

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

interface WaterRepository {
    fun observeEntries(from: Instant, to: Instant): Flow<List<WaterEntry>>
    suspend fun total(from: Instant, to: Instant): Int
    suspend fun add(amountMl: Int, at: Instant): Long
    suspend fun delete(id: Long)

    val settings: Flow<WaterSettings>
    suspend fun updateSettings(change: (WaterSettings) -> WaterSettings)
}

/** Start and end (not included) of a day on the phone's clock. */
data class DayRange(val start: Instant, val end: Instant)

fun AppClock.rangeOf(date: LocalDate): DayRange {
    val zone = timeZone()
    return DayRange(date.atStartOfDayIn(zone), date.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone))
}

object WaterAmounts {
    const val GLASS = 250
    const val BOTTLE = 500
}
