package app.daylo.feature.prayer.domain.repository

import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AdhkarCollection
import app.daylo.feature.prayer.domain.model.AdhkarDayProgress
import app.daylo.feature.prayer.domain.model.PrayerAlarmDeviceStatus
import app.daylo.feature.prayer.domain.model.PrayerSettings
import app.daylo.feature.prayer.domain.model.PrayerSoundChoice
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

interface AdhkarProgressRepository {
    fun observeProgress(date: LocalDate): Flow<AdhkarDayProgress>
    suspend fun markCompleted(date: LocalDate, collection: AdhkarCollection, prayer: PrayerName? = null)
    suspend fun clearCompleted(date: LocalDate, collection: AdhkarCollection, prayer: PrayerName? = null)
}

interface PrayerAlarmGateway {
    fun status(): PrayerAlarmDeviceStatus
    fun showAlarmVolumeUi()
    suspend fun testTakbeerAlert(
        title: String,
        body: String,
        stopLabel: String,
        sound: PrayerSoundChoice,
    )
    fun stopActiveAlarm()
}
