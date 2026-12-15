package app.daylo.feature.prayer.domain.repository

import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.PrayerSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface PrayerSettingsRepository {
    val settings: Flow<PrayerSettings>
    suspend fun update(transform: (PrayerSettings) -> PrayerSettings)
}

interface PrayerLogRepository {
    fun observePrayed(date: LocalDate): Flow<Set<PrayerName>>
    suspend fun prayedOn(date: LocalDate): Set<PrayerName>
    suspend fun setPrayed(date: LocalDate, prayer: PrayerName, prayed: Boolean)
}
