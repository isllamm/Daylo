package app.daylo.feature.water.data.api

import app.daylo.core.common.AppClock
import app.daylo.feature.water.api.WaterDay
import app.daylo.feature.water.api.WaterToday
import app.daylo.feature.water.domain.repository.WaterRepository
import app.daylo.feature.water.domain.rules.rangeOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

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
