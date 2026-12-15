package app.daylo.feature.prayer.presentation.settings

import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AsrMethod
import app.daylo.feature.prayer.domain.model.CalculationMethod
import app.daylo.feature.prayer.domain.model.CityPreset
import app.daylo.feature.prayer.domain.model.PrayerAlarmDeviceStatus
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.model.PrayerSettings
import app.daylo.feature.prayer.domain.model.PrayerSoundChoice
import app.daylo.feature.prayer.domain.rules.EgyptAndArabCities

data class PrayerSettingsState(
    val settings: PrayerSettings = PrayerSettings(),
    val cityQuery: String = "",
    val filteredCities: List<CityPreset> = EgyptAndArabCities.all,
    val alarmStatus: PrayerAlarmDeviceStatus? = null,
    val testingAlert: Boolean = false,
)

sealed interface PrayerSettingsIntent {
    data object Refresh : PrayerSettingsIntent
    data class CityQuery(val text: String) : PrayerSettingsIntent
    data class SelectCity(val city: CityPreset) : PrayerSettingsIntent
    data class SelectMethod(val method: CalculationMethod) : PrayerSettingsIntent
    data class SelectAsrMethod(val asrMethod: AsrMethod) : PrayerSettingsIntent
    data class SelectSound(val sound: PrayerSoundChoice) : PrayerSettingsIntent
    data class SelectPreReminder(val minutes: Int) : PrayerSettingsIntent
    data class SelectAlertMode(val prayer: PrayerName, val mode: PrayerAlertMode) : PrayerSettingsIntent
    data class AdjustOffset(val prayer: PrayerName, val deltaMinutes: Int) : PrayerSettingsIntent
    data object OpenAlarmVolume : PrayerSettingsIntent
    data class TestTakbeer(val title: String, val body: String, val stopLabel: String) : PrayerSettingsIntent
    data object StopAlert : PrayerSettingsIntent
    data object Back : PrayerSettingsIntent
}

sealed interface PrayerSettingsEffect {
    data object Back : PrayerSettingsEffect
    data class CitySelected(val nameEn: String, val nameAr: String) : PrayerSettingsEffect
    data object TestAlertStarted : PrayerSettingsEffect
}
