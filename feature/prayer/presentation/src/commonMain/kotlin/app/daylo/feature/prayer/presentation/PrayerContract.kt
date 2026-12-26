package app.daylo.feature.prayer.presentation

import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AdhkarCatalog
import app.daylo.feature.prayer.domain.model.AdhkarCollection
import app.daylo.feature.prayer.domain.model.AdhkarDayProgress
import app.daylo.feature.prayer.domain.model.DhikrItem
import app.daylo.feature.prayer.domain.model.PrayerAlarmDeviceStatus
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.model.PrayerSettings
import kotlinx.datetime.LocalDate

data class PrayerState(
    val loading: Boolean = true,
    val selectedDate: LocalDate? = null,
    val isToday: Boolean = true,
    val summary: PrayerDaySummary? = null,
    val settings: PrayerSettings = PrayerSettings(),
    val alarmStatus: PrayerAlarmDeviceStatus? = null,
    val countdownHours: Int = 0,
    val countdownMinutes: Int = 0,
    val countdownSeconds: Int = 0,
    val testingAlert: Boolean = false,
    val adhkarProgress: AdhkarDayProgress? = null,
    val visibleAdhkarCollections: List<AdhkarCollection> = AdhkarCollection.entries,
    val pendingPostPrayer: PrayerName? = null,
    val adhkarCollection: AdhkarCollection? = AdhkarCollection.Morning,
    val adhkarIndex: Int = 0,
    val adhkarCount: Int = 0,
    val adhkarPopToggle: Boolean = false,
) {
    val adhkarItems: List<DhikrItem> get() = adhkarCollection?.let(AdhkarCatalog::itemsFor).orEmpty()
    val currentDhikr: DhikrItem?
        get() = adhkarItems.getOrNull(adhkarIndex.coerceIn(0, (adhkarItems.size - 1).coerceAtLeast(0)))
}

sealed interface PrayerIntent {
    data object Refresh : PrayerIntent
    data object PreviousDay : PrayerIntent
    data object NextDay : PrayerIntent
    data object GoToday : PrayerIntent
    data class TogglePrayed(val prayer: PrayerName) : PrayerIntent
    data class CycleAlertMode(val prayer: PrayerName) : PrayerIntent
    data object OpenSettings : PrayerIntent
    data object OpenAlarmVolume : PrayerIntent
    data class TestTakbeer(val title: String, val body: String, val stopLabel: String) : PrayerIntent
    data object StopAlert : PrayerIntent
    data class SelectAdhkarCollection(val collection: AdhkarCollection) : PrayerIntent
    data object TapDhikr : PrayerIntent
    data object NextDhikr : PrayerIntent
    data object PrevDhikr : PrayerIntent
    data object ResetDhikr : PrayerIntent
    data object CompleteCurrentAdhkar : PrayerIntent
    data class ReopenAdhkar(val collection: AdhkarCollection, val prayer: PrayerName? = null) : PrayerIntent
}

sealed interface PrayerEffect {
    data object OpenSettings : PrayerEffect
    data class AlertModeChanged(val prayer: PrayerName, val mode: PrayerAlertMode) : PrayerEffect
    data class PrayedToggled(val prayer: PrayerName, val prayed: Boolean) : PrayerEffect
    data class AdhkarCompleted(val collection: AdhkarCollection, val prayer: PrayerName?) : PrayerEffect
    data object TestAlertStarted : PrayerEffect
}
