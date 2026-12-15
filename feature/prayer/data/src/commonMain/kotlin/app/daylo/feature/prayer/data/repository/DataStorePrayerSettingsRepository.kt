package app.daylo.feature.prayer.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AsrMethod
import app.daylo.feature.prayer.domain.model.CalculationMethod
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.model.PrayerSettings
import app.daylo.feature.prayer.domain.model.PrayerSoundChoice
import app.daylo.feature.prayer.domain.repository.PrayerSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import okio.IOException

/**
 * Persists Prayer settings under `prayer_*` keys so encrypted backups keep your city,
 * calculation method, and per-prayer alarm choices across phones.
 */
class DataStorePrayerSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : PrayerSettingsRepository {

    override val settings: Flow<PrayerSettings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toPrayerSettings() }
        .distinctUntilChanged()

    override suspend fun update(transform: (PrayerSettings) -> PrayerSettings) {
        dataStore.edit { prefs ->
            val next = transform(prefs.toPrayerSettings())
            prefs[CITY_ID] = next.cityId
            prefs[CUSTOM_NAME] = next.customName
            prefs[LATITUDE] = next.latitude
            prefs[LONGITUDE] = next.longitude
            prefs[METHOD] = next.method.name
            prefs[ASR_METHOD] = next.asrMethod.name
            prefs[SOUND] = next.sound.name
            prefs[PRE_REMINDER_MINUTES] = next.preReminderMinutes
            PrayerName.entries.forEach { prayer ->
                prefs[alertModeKey(prayer)] = next.alertModeFor(prayer).name
                val offset = next.offsetFor(prayer)
                if (offset == 0) {
                    prefs.remove(offsetKey(prayer))
                } else {
                    prefs[offsetKey(prayer)] = offset
                }
            }
        }
    }

    private fun Preferences.toPrayerSettings(): PrayerSettings {
        val defaults = PrayerSettings()
        val modes = PrayerName.entries.associateWith { prayer ->
            val saved = this[alertModeKey(prayer)]
            PrayerAlertMode.entries.firstOrNull { it.name == saved } ?: defaults.alertModeFor(prayer)
        }
        val offsets = buildMap {
            PrayerName.entries.forEach { prayer ->
                val value = this@toPrayerSettings[offsetKey(prayer)]
                if (value != null && value != 0) {
                    put(prayer, value.coerceIn(-30, 30))
                }
            }
        }
        return PrayerSettings(
            cityId = this[CITY_ID] ?: defaults.cityId,
            customName = this[CUSTOM_NAME] ?: defaults.customName,
            latitude = this[LATITUDE] ?: defaults.latitude,
            longitude = this[LONGITUDE] ?: defaults.longitude,
            method = CalculationMethod.entries.firstOrNull { it.name == this[METHOD] } ?: defaults.method,
            asrMethod = AsrMethod.entries.firstOrNull { it.name == this[ASR_METHOD] } ?: defaults.asrMethod,
            sound = PrayerSoundChoice.entries.firstOrNull { it.name == this[SOUND] } ?: defaults.sound,
            preReminderMinutes = this[PRE_REMINDER_MINUTES] ?: defaults.preReminderMinutes,
            alertModes = modes,
            minuteOffsets = offsets,
        )
    }

    private companion object {
        val CITY_ID = stringPreferencesKey("prayer_city_id")
        val CUSTOM_NAME = stringPreferencesKey("prayer_custom_name")
        val LATITUDE = doublePreferencesKey("prayer_latitude")
        val LONGITUDE = doublePreferencesKey("prayer_longitude")
        val METHOD = stringPreferencesKey("prayer_method")
        val ASR_METHOD = stringPreferencesKey("prayer_asr_method")
        val SOUND = stringPreferencesKey("prayer_sound")
        val PRE_REMINDER_MINUTES = intPreferencesKey("prayer_pre_reminder_minutes")

        fun alertModeKey(prayer: PrayerName) = stringPreferencesKey("prayer_alert_${prayer.name.lowercase()}")
        fun offsetKey(prayer: PrayerName) = intPreferencesKey("prayer_offset_${prayer.name.lowercase()}")
    }
}
