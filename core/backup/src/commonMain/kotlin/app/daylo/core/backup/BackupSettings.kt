package app.daylo.core.backup

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import okio.IOException
import kotlin.time.Instant

/** When this phone last made a backup, and whether to remind about it every month. */
interface BackupSettings {
    /** Null when this phone never made (or restored) a backup. */
    val lastBackupAt: Flow<Instant?>

    /** On by default. */
    val monthlyReminder: Flow<Boolean>

    suspend fun setLastBackupAt(at: Instant)

    suspend fun setMonthlyReminder(on: Boolean)
}

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class DataStoreBackupSettings(private val dataStore: DataStore<Preferences>) : BackupSettings {
    private val preferences = dataStore.data.catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }

    override val lastBackupAt: Flow<Instant?> =
        preferences.map { it[LAST_BACKUP]?.let(Instant::fromEpochMilliseconds) }.distinctUntilChanged()

    override val monthlyReminder: Flow<Boolean> = preferences.map { it[MONTHLY_REMINDER] ?: true }.distinctUntilChanged()

    override suspend fun setLastBackupAt(at: Instant) {
        dataStore.edit { it[LAST_BACKUP] = at.toEpochMilliseconds() }
    }

    override suspend fun setMonthlyReminder(on: Boolean) {
        dataStore.edit { it[MONTHLY_REMINDER] = on }
    }

    private companion object {
        /** Belongs to this phone, so a restore never overwrites it (see [RoomBackupService.DEVICE_ONLY_PREFIX]). */
        val LAST_BACKUP = longPreferencesKey("${RoomBackupService.DEVICE_ONLY_PREFIX}last_backup_at")
        val MONTHLY_REMINDER = booleanPreferencesKey("backup_monthly_reminder")
    }
}
