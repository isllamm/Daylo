package app.daylo.feature.water.api

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

data class WaterDay(val date: LocalDate, val totalMl: Int, val goalMl: Int)

/** Water as Today sees it. The water feature provides it. */
interface WaterToday {
    fun observeDay(date: LocalDate): Flow<WaterDay>

    /** Adds a drink now and returns its id. */
    suspend fun add(amountMl: Int): Long
}
