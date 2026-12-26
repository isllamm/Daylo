package app.daylo.feature.prayer.presentation

import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AdhkarCollection
import app.daylo.feature.prayer.domain.model.AdhkarDayProgress
import app.daylo.feature.prayer.domain.model.PrayerAlarmDeviceStatus
import app.daylo.feature.prayer.domain.model.PrayerSettings
import app.daylo.feature.prayer.domain.model.PrayerSoundChoice
import app.daylo.feature.prayer.domain.repository.AdhkarProgressRepository
import app.daylo.feature.prayer.domain.repository.PrayerAlarmGateway
import app.daylo.feature.prayer.domain.repository.PrayerLogRepository
import app.daylo.feature.prayer.domain.repository.PrayerSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate

internal class FakePrayerSettingsRepository(
    initial: PrayerSettings = PrayerSettings(),
) : PrayerSettingsRepository {
    val state = MutableStateFlow(initial)
    override val settings: Flow<PrayerSettings> = state

    override suspend fun update(transform: (PrayerSettings) -> PrayerSettings) {
        state.update(transform)
    }
}

internal class FakePrayerLogRepository : PrayerLogRepository {
    private val logs = MutableStateFlow<Map<LocalDate, Set<PrayerName>>>(emptyMap())

    override fun observePrayed(date: LocalDate): Flow<Set<PrayerName>> =
        logs.map { it[date].orEmpty() }

    override suspend fun prayedOn(date: LocalDate): Set<PrayerName> = logs.value[date].orEmpty()

    override suspend fun setPrayed(date: LocalDate, prayer: PrayerName, prayed: Boolean) {
        if (!prayer.isObligatory) return
        logs.update { current ->
            val prev = current[date].orEmpty()
            val next = if (prayed) prev + prayer else prev - prayer
            current + (date to next)
        }
    }
}

internal class FakePrayerAlarmGateway(
    var deviceStatus: PrayerAlarmDeviceStatus = PrayerAlarmDeviceStatus(
        alarmVolumePercent = 80,
        isRingerSilent = true,
        notificationsAllowed = true,
        canScheduleExactAlarms = true,
    ),
) : PrayerAlarmGateway {
    var volumeShownCount = 0
    val testCalls = mutableListOf<Triple<String, String, PrayerSoundChoice>>()
    var stopCount = 0

    override fun status(): PrayerAlarmDeviceStatus = deviceStatus

    override fun showAlarmVolumeUi() {
        volumeShownCount++
    }

    override suspend fun testTakbeerAlert(
        title: String,
        body: String,
        stopLabel: String,
        sound: PrayerSoundChoice,
    ) {
        testCalls += Triple(title, body, sound)
    }

    override fun stopActiveAlarm() {
        stopCount++
    }
}

internal class FakeAdhkarProgressRepository : AdhkarProgressRepository {
    private val progress = MutableStateFlow<Map<LocalDate, AdhkarDayProgress>>(emptyMap())

    override fun observeProgress(date: LocalDate): Flow<AdhkarDayProgress> =
        progress.map { it[date] ?: AdhkarDayProgress(date) }

    override suspend fun markCompleted(date: LocalDate, collection: AdhkarCollection, prayer: PrayerName?) {
        progress.update { current ->
            val prev = current[date] ?: AdhkarDayProgress(date)
            val next = when (collection) {
                AdhkarCollection.Morning -> prev.copy(morningDone = true)
                AdhkarCollection.Evening -> prev.copy(eveningDone = true)
                AdhkarCollection.Sleep -> prev.copy(sleepDone = true)
                AdhkarCollection.PostPrayer -> if (prayer != null && prayer.isObligatory) {
                    prev.copy(completedPostPrayers = prev.completedPostPrayers + prayer)
                } else {
                    prev
                }
            }
            current + (date to next)
        }
    }

    override suspend fun clearCompleted(date: LocalDate, collection: AdhkarCollection, prayer: PrayerName?) {
        progress.update { current ->
            val prev = current[date] ?: return@update current
            val next = when (collection) {
                AdhkarCollection.Morning -> prev.copy(morningDone = false)
                AdhkarCollection.Evening -> prev.copy(eveningDone = false)
                AdhkarCollection.Sleep -> prev.copy(sleepDone = false)
                AdhkarCollection.PostPrayer -> if (prayer == null) {
                    prev.copy(completedPostPrayers = emptySet())
                } else {
                    prev.copy(completedPostPrayers = prev.completedPostPrayers - prayer)
                }
            }
            current + (date to next)
        }
    }
}
