package app.daylo.feature.water.impl.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import app.daylo.core.common.AppClock
import app.daylo.core.database.water.WaterDao
import app.daylo.core.database.water.WaterEntryEntity
import app.daylo.feature.water.api.WaterDay
import app.daylo.feature.water.api.WaterToday
import app.daylo.feature.water.impl.domain.WaterEntry
import app.daylo.feature.water.impl.domain.WaterRepository
import app.daylo.feature.water.impl.domain.WaterSettings
import app.daylo.feature.water.impl.domain.rangeOf
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class WaterDataRepository(
    private val dao: WaterDao,
    private val dataStore: DataStore<Preferences>,
) : WaterRepository {

    override fun observeEntries(from: Instant, to: Instant): Flow<List<WaterEntry>> =
        dao.observeBetween(from.toEpochMilliseconds(), to.toEpochMilliseconds()).map { rows ->
            rows.map { WaterEntry(it.id, it.amountMl, Instant.fromEpochMilliseconds(it.at)) }
        }

    override suspend fun total(from: Instant, to: Instant): Int =
        dao.totalBetween(from.toEpochMilliseconds(), to.toEpochMilliseconds())

    override suspend fun add(amountMl: Int, at: Instant): Long =
        dao.insert(WaterEntryEntity(amountMl = amountMl, at = at.toEpochMilliseconds()))

    override suspend fun delete(id: Long) = dao.delete(id)

    override val settings: Flow<WaterSettings> = dataStore.data
        // A broken settings file falls back to the defaults instead of crashing.
        .catch { emit(emptyPreferences()) }
        .map { it.toWaterSettings() }
        .distinctUntilChanged()

    override suspend fun updateSettings(change: (WaterSettings) -> WaterSettings) {
        dataStore.edit { preferences ->
            val next = change(preferences.toWaterSettings())
            preferences[GOAL] = next.goalMl
            preferences[REMINDERS_ON] = next.remindersOn
            preferences[EVERY_MINUTES] = next.everyMinutes
            preferences[FROM_MINUTE] = next.from.hour * 60 + next.from.minute
            preferences[UNTIL_MINUTE] = next.until.hour * 60 + next.until.minute
        }
    }

    private fun Preferences.toWaterSettings(): WaterSettings {
        val defaults = WaterSettings()
        return WaterSettings(
            goalMl = this[GOAL] ?: defaults.goalMl,
            remindersOn = this[REMINDERS_ON] ?: defaults.remindersOn,
            everyMinutes = this[EVERY_MINUTES] ?: defaults.everyMinutes,
            from = this[FROM_MINUTE]?.toTime() ?: defaults.from,
            until = this[UNTIL_MINUTE]?.toTime() ?: defaults.until,
        )
    }

    private fun Int.toTime() = coerceIn(0, 24 * 60 - 1).let { LocalTime(it / 60, it % 60) }

    // Water's own keys in the app's settings file.
    private companion object {
        val GOAL = intPreferencesKey("water_goal_ml")
        val REMINDERS_ON = booleanPreferencesKey("water_reminders_on")
        val EVERY_MINUTES = intPreferencesKey("water_every_minutes")
        val FROM_MINUTE = intPreferencesKey("water_from_minute")
        val UNTIL_MINUTE = intPreferencesKey("water_until_minute")
    }
}

/** What Today may know about water (see the api module). */
@Inject
@ContributesBinding(AppScope::class)
class WaterTodayProvider(
    private val repository: WaterRepository,
    private val clock: AppClock,
) : WaterToday {
    override fun observeDay(date: LocalDate): Flow<WaterDay> {
        val range = clock.rangeOf(date)
        return combine(repository.observeEntries(range.start, range.end), repository.settings) { entries, settings ->
            WaterDay(date, entries.sumOf { it.amountMl }, settings.goalMl)
        }
    }

    override suspend fun add(amountMl: Int): Long = repository.add(amountMl, clock.now())
}
