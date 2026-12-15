package app.daylo.feature.prayer.domain.model

import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.rules.EgyptAndArabCities
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** How Daylo notifies when a prayer enters. */
enum class PrayerAlertMode {
    /** High-priority alarm audio channel that rings even while phone ringer is silent/vibrate. */
    AlarmBypassSilent,

    /** Standard notification sound respecting phone ringer mode. */
    Normal,

    /** No alert scheduled for this prayer. */
    Off,
}

/** Sound played by silent-bypass prayer alarms. */
enum class PrayerSoundChoice {
    Takbeer,
    SystemAlarm,
}

/** Standard twilight conventions for Fajr and Isha. */
enum class CalculationMethod(
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaIntervalMinutes: Int?,
) {
    Egyptian(fajrAngle = 19.5, ishaAngle = 17.5, ishaIntervalMinutes = null),
    UmmAlQura(fajrAngle = 18.5, ishaAngle = null, ishaIntervalMinutes = 90),
    MuslimWorldLeague(fajrAngle = 18.0, ishaAngle = 17.0, ishaIntervalMinutes = null),
    ISNA(fajrAngle = 15.0, ishaAngle = 15.0, ishaIntervalMinutes = null),
    Karachi(fajrAngle = 18.0, ishaAngle = 18.0, ishaIntervalMinutes = null),
}

enum class AsrMethod(val shadowFactor: Double) {
    Standard(1.0),
    Hanafi(2.0),
}

data class CityPreset(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val countryEn: String,
    val countryAr: String,
    val latitude: Double,
    val longitude: Double,
    val defaultMethod: CalculationMethod,
)

data class PrayerSettings(
    val cityId: String = EgyptAndArabCities.CAIRO_ID,
    val customName: String = "",
    val latitude: Double = EgyptAndArabCities.CAIRO_LAT,
    val longitude: Double = EgyptAndArabCities.CAIRO_LON,
    val method: CalculationMethod = CalculationMethod.Egyptian,
    val asrMethod: AsrMethod = AsrMethod.Standard,
    val sound: PrayerSoundChoice = PrayerSoundChoice.Takbeer,
    val preReminderMinutes: Int = 0,
    val alertModes: Map<PrayerName, PrayerAlertMode> = defaultAlertModes(),
    val minuteOffsets: Map<PrayerName, Int> = emptyMap(),
) {
    fun alertModeFor(prayer: PrayerName): PrayerAlertMode =
        alertModes[prayer] ?: defaultAlertModes().getValue(prayer)

    fun offsetFor(prayer: PrayerName): Int = minuteOffsets[prayer] ?: 0

    companion object {
        fun defaultAlertModes(): Map<PrayerName, PrayerAlertMode> = mapOf(
            PrayerName.Fajr to PrayerAlertMode.AlarmBypassSilent,
            PrayerName.Sunrise to PrayerAlertMode.Off,
            PrayerName.Dhuhr to PrayerAlertMode.AlarmBypassSilent,
            PrayerName.Asr to PrayerAlertMode.AlarmBypassSilent,
            PrayerName.Maghrib to PrayerAlertMode.AlarmBypassSilent,
            PrayerName.Isha to PrayerAlertMode.AlarmBypassSilent,
        )
    }
}

data class CalculatedDayPrayers(
    val date: LocalDate,
    val times: Map<PrayerName, LocalTime>,
)

/** Snapshot of phone alarm audio & permission state for silent-bypass verification. */
data class PrayerAlarmDeviceStatus(
    val alarmVolumePercent: Int,
    val isRingerSilent: Boolean,
    val notificationsAllowed: Boolean,
    val canScheduleExactAlarms: Boolean,
)
