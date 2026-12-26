package app.daylo.feature.prayer.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AdhkarCollection
import app.daylo.feature.prayer.domain.model.AdhkarDayProgress
import app.daylo.feature.prayer.domain.repository.AdhkarProgressRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import okio.IOException

/**
 * Persists daily Adhkar completion under `prayer_adhkar_*` keys so progress survives restarts
 * and resets automatically when the calendar day changes.
 */
class DataStoreAdhkarProgressRepository(
    private val dataStore: DataStore<Preferences>,
) : AdhkarProgressRepository {

    override fun observeProgress(date: LocalDate): Flow<AdhkarDayProgress> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs -> prefs.toProgress(date) }
        .distinctUntilChanged()

    override suspend fun markCompleted(date: LocalDate, collection: AdhkarCollection, prayer: PrayerName?) {
        dataStore.edit { prefs ->
            val current = prefs.toProgress(date)
            val next = when (collection) {
                AdhkarCollection.Morning -> current.copy(morningDone = true)
                AdhkarCollection.Evening -> current.copy(eveningDone = true)
                AdhkarCollection.Sleep -> current.copy(sleepDone = true)
                AdhkarCollection.PostPrayer -> {
                    if (prayer == null || !prayer.isObligatory) return@edit
                    current.copy(completedPostPrayers = current.completedPostPrayers + prayer)
                }
            }
            prefs[DATE_KEY] = date.toEpochDays().toString()
            prefs[MORNING_KEY] = next.morningDone
            prefs[EVENING_KEY] = next.eveningDone
            prefs[SLEEP_KEY] = next.sleepDone
            prefs[POST_PRAYERS_KEY] = next.completedPostPrayers.joinToString(",") { it.name }
        }
    }

    override suspend fun clearCompleted(date: LocalDate, collection: AdhkarCollection, prayer: PrayerName?) {
        dataStore.edit { prefs ->
            if (prefs[DATE_KEY] != date.toEpochDays().toString()) return@edit
            val current = prefs.toProgress(date)
            val next = when (collection) {
                AdhkarCollection.Morning -> current.copy(morningDone = false)
                AdhkarCollection.Evening -> current.copy(eveningDone = false)
                AdhkarCollection.Sleep -> current.copy(sleepDone = false)
                AdhkarCollection.PostPrayer -> {
                    if (prayer == null) {
                        current.copy(completedPostPrayers = emptySet())
                    } else {
                        current.copy(completedPostPrayers = current.completedPostPrayers - prayer)
                    }
                }
            }
            prefs[MORNING_KEY] = next.morningDone
            prefs[EVENING_KEY] = next.eveningDone
            prefs[SLEEP_KEY] = next.sleepDone
            prefs[POST_PRAYERS_KEY] = next.completedPostPrayers.joinToString(",") { it.name }
        }
    }

    private fun Preferences.toProgress(date: LocalDate): AdhkarDayProgress {
        if (this[DATE_KEY] != date.toEpochDays().toString()) {
            return AdhkarDayProgress(date)
        }
        val postPrayers = this[POST_PRAYERS_KEY]
            .orEmpty()
            .split(",")
            .mapNotNull { token -> PrayerName.entries.firstOrNull { it.name == token && it.isObligatory } }
            .toSet()
        return AdhkarDayProgress(
            date = date,
            morningDone = this[MORNING_KEY] ?: false,
            eveningDone = this[EVENING_KEY] ?: false,
            sleepDone = this[SLEEP_KEY] ?: false,
            completedPostPrayers = postPrayers,
        )
    }

    private companion object {
        val DATE_KEY = stringPreferencesKey("prayer_adhkar_date")
        val MORNING_KEY = booleanPreferencesKey("prayer_adhkar_morning")
        val EVENING_KEY = booleanPreferencesKey("prayer_adhkar_evening")
        val SLEEP_KEY = booleanPreferencesKey("prayer_adhkar_sleep")
        val POST_PRAYERS_KEY = stringPreferencesKey("prayer_adhkar_post_prayers")
    }
}
