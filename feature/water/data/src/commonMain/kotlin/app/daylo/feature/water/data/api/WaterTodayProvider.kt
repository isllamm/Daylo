package app.daylo.feature.water.data.api

import app.daylo.core.common.AppClock
import app.daylo.feature.water.api.WaterAssistantApi
import app.daylo.feature.water.api.WaterDay
import app.daylo.feature.water.api.WaterToday
import app.daylo.feature.water.domain.repository.WaterRepository
import app.daylo.feature.water.domain.rules.rangeOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** What Today may know about water (see the api module). */
class WaterTodayProvider(
    private val repository: WaterRepository,
    private val clock: AppClock,
) : WaterToday {
    override fun observeDay(date: LocalDate): Flow<WaterDay> {
        val range = clock.rangeOf(date)
        return combine(repository.observeEntries(range.start, range.end), repository.settings) { entries, settings ->
            WaterDay(date, entries.sumOf { it.amountMl }, settings.goalMl)
        }
    }

    override suspend fun add(amountMl: Int): Long = repository.add(amountMl, clock.now())
}

class WaterAssistantApiImpl(
    private val repository: WaterRepository,
    private val clock: AppClock,
) : WaterAssistantApi {
    override suspend fun recentDays(days: Int, today: LocalDate): List<WaterDay> {
        val goalMl = repository.settings.first().goalMl
        val span = days.coerceIn(1, 30)
        return ((span - 1) downTo 0).map { offset ->
            val date = today.minus(DatePeriod(days = offset))
            val range = clock.rangeOf(date)
            WaterDay(date = date, totalMl = repository.total(range.start, range.end), goalMl = goalMl)
        }
    }
}
