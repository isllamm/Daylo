package app.daylo.feature.water.api

import kotlinx.datetime.LocalDate

/** Water history summary exposed to the Assistant feature. */
interface WaterAssistantApi {
    suspend fun recentDays(days: Int, today: LocalDate): List<WaterDay>
}
