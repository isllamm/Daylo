package app.daylo.feature.water.domain.repository

import app.daylo.feature.water.domain.model.WaterEntry
import app.daylo.feature.water.domain.model.WaterSettings
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

interface WaterRepository {
    fun observeEntries(from: Instant, to: Instant): Flow<List<WaterEntry>>
    suspend fun total(from: Instant, to: Instant): Int
    suspend fun add(amountMl: Int, at: Instant): Long
    suspend fun delete(id: Long)

    val settings: Flow<WaterSettings>
    suspend fun updateSettings(change: (WaterSettings) -> WaterSettings)
}

interface WaterNotificationGateway {
    suspend fun isAllowed(): Boolean
    suspend fun request(openSettingsIfBlocked: Boolean): Boolean
}
