package app.daylo.core.backup

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.room3.withWriteTransaction
import app.daylo.core.common.AppClock
import app.daylo.core.common.AppDispatchers
import app.daylo.core.database.AppDatabase
import app.daylo.core.database.DATABASE_VERSION
import app.daylo.core.database.backup.BackupDao
import app.daylo.core.database.seed.DatabaseSeeder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Instant

/**
 * Reads every table and setting into a [BackupSnapshot], and writes one back.
 * Settings whose key starts with [DEVICE_ONLY_PREFIX] belong to this phone and are never saved or replaced.
 */
class RoomBackupService(
    private val database: AppDatabase,
    private val dao: BackupDao,
    private val dataStore: DataStore<Preferences>,
    private val seeders: Set<DatabaseSeeder>,
    private val clock: AppClock,
    private val dispatchers: AppDispatchers,
) : BackupService {
    /** Lower only in tests, where 600 000 rounds would be slow. */
    internal var rounds: Int = BackupLock.DEFAULT_ROUNDS

    override suspend fun export(passphrase: String): ByteArray {
        require(passphrase.length >= BackupService.MIN_PASSPHRASE_LENGTH) { "Passphrase too short" }
        val snapshot = read()
        val plain = BackupSnapshot.json.encodeToString(BackupSnapshot.serializer(), snapshot).encodeToByteArray()
        return withContext(dispatchers.default) { BackupLock.lock(plain, passphrase, rounds) }
    }

    override fun inspect(file: ByteArray): BackupProblem? = BackupLock.inspect(file)

    override suspend fun restore(file: ByteArray, passphrase: String): RestoredBackup {
        val plain = withContext(dispatchers.default) { BackupLock.unlock(file, passphrase) }
        val snapshot = decode(plain.decodeToString())
        write(snapshot)
        return RestoredBackup(Instant.fromEpochMilliseconds(snapshot.createdAtMillis), snapshot.itemCount)
    }

    private suspend fun read(): BackupSnapshot {
        // One transaction, so the file never mixes data from before and after a change.
        val tables = database.withWriteTransaction {
            BackupSnapshot(
                databaseVersion = DATABASE_VERSION,
                createdAtMillis = clock.now().toEpochMilliseconds(),
                categories = dao.categories(),
                medicines = dao.medicines(),
                medicineSchedules = dao.medicineSchedules(),
                doseLogs = dao.doseLogs(),
                waterEntries = dao.waterEntries(),
                bills = dao.bills(),
                expenses = dao.expenses(),
                capturedTransactions = dao.capturedTransactions(),
                savingsGoals = dao.savingsGoals(),
                savingsEntries = dao.savingsEntries(),
                books = dao.books(),
                notes = dao.notes(),
                tags = dao.tags(),
                noteTags = dao.noteTags(),
                exercises = dao.exercises(),
                workouts = dao.workouts(),
                workoutSets = dao.workoutSets(),
                workoutTemplates = dao.workoutTemplates(),
                prayerLogs = dao.prayerLogs(),
                dailyTasks = dao.dailyTasks(),
                habits = dao.habits(),
                habitLogs = dao.habitLogs(),
                focusSessions = dao.focusSessions(),
            )
        }
        return tables.copy(settings = readSettings())
    }

    private fun decode(text: String): BackupSnapshot {
        try {
            val version = BackupSnapshot.json.parseToJsonElement(text).jsonObject["databaseVersion"]?.jsonPrimitive?.int
                ?: throw BackupException(BackupProblem.Damaged)
            if (version > DATABASE_VERSION) throw BackupException(BackupProblem.FromNewerApp)
            return BackupSnapshot.json.decodeFromString(BackupSnapshot.serializer(), text)
        } catch (_: IllegalArgumentException) {
            // Bad JSON, a missing field or a wrong type (SerializationException is one of these).
            throw BackupException(BackupProblem.Damaged)
        }
    }

    private suspend fun write(snapshot: BackupSnapshot) {
        try {
            database.withWriteTransaction<Unit> {
                // Children before parents, so no foreign key is ever broken.
                dao.clearSnoozes()
                dao.clearDoseLogs()
                dao.clearMedicineSchedules()
                dao.clearMedicines()
                dao.clearWaterEntries()
                dao.clearCapturedTransactions()
                dao.clearExpenses()
                dao.clearBills()
                dao.clearSavingsEntries()
                dao.clearSavingsGoals()
                dao.clearCategories()
                dao.clearBooks()
                dao.clearNoteTags()
                // The notes' search index follows the note table by itself.
                dao.clearNotes()
                dao.clearTags()
                dao.clearWorkoutSets()
                dao.clearWorkouts()
                dao.clearWorkoutTemplates()
                dao.clearExercises()
                dao.clearPrayerLogs()
                dao.clearHabitLogs()
                dao.clearHabits()
                dao.clearDailyTasks()
                dao.clearFocusSessions()
                // Parents before children.
                dao.insertCategories(snapshot.categories)
                dao.insertMedicines(snapshot.medicines)
                dao.insertMedicineSchedules(snapshot.medicineSchedules)
                dao.insertDoseLogs(snapshot.doseLogs)
                dao.insertWaterEntries(snapshot.waterEntries)
                dao.insertBills(snapshot.bills)
                dao.insertExpenses(snapshot.expenses)
                dao.insertCapturedTransactions(snapshot.capturedTransactions)
                dao.insertSavingsGoals(snapshot.savingsGoals)
                dao.insertSavingsEntries(snapshot.savingsEntries)
                dao.insertBooks(snapshot.books)
                dao.insertNotes(snapshot.notes)
                dao.insertTags(snapshot.tags)
                dao.insertNoteTags(snapshot.noteTags)
                dao.insertExercises(snapshot.exercises)
                dao.insertWorkouts(snapshot.workouts)
                dao.insertWorkoutSets(snapshot.workoutSets)
                dao.insertWorkoutTemplates(snapshot.workoutTemplates)
                dao.insertPrayerLogs(snapshot.prayerLogs)
                dao.insertDailyTasks(snapshot.dailyTasks)
                dao.insertHabits(snapshot.habits)
                dao.insertHabitLogs(snapshot.habitLogs)
                dao.insertFocusSessions(snapshot.focusSessions)
                // Rows the app needs (built-in categories) come back if the file had none.
                seeders.forEach { it.seed() }
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: RuntimeException) {
            // A row that breaks a rule of the tables (for example a missing parent) means a broken file.
            // The transaction is rolled back, so the phone keeps its data.
            throw BackupException(BackupProblem.Damaged)
        }
        writeSettings(snapshot.settings)
    }

    private suspend fun readSettings(): List<StoredSetting> =
        dataStore.data.first().asMap().mapNotNull { (key, value) ->
            if (key.name.startsWith(DEVICE_ONLY_PREFIX)) return@mapNotNull null
            when (value) {
                is String -> StoredSetting(key.name, SettingType.Text, value)
                is Int -> StoredSetting(key.name, SettingType.Int, value.toString())
                is Long -> StoredSetting(key.name, SettingType.Long, value.toString())
                is Boolean -> StoredSetting(key.name, SettingType.Boolean, value.toString())
                is Float -> StoredSetting(key.name, SettingType.Float, value.toString())
                is Double -> StoredSetting(key.name, SettingType.Double, value.toString())
                is Set<*> -> StoredSetting(key.name, SettingType.TextSet, values = value.map { it.toString() }.sorted())
                else -> null
            }
        }.sortedBy { it.key }

    private suspend fun writeSettings(settings: List<StoredSetting>) {
        dataStore.edit { preferences ->
            preferences.asMap().keys
                .filterNot { it.name.startsWith(DEVICE_ONLY_PREFIX) }
                .forEach { preferences.remove(it) }
            settings.filterNot { it.key.startsWith(DEVICE_ONLY_PREFIX) }.forEach { setting ->
                when (setting.type) {
                    SettingType.Text -> preferences[stringPreferencesKey(setting.key)] = setting.value
                    SettingType.Int -> setting.value.toIntOrNull()?.let { preferences[intPreferencesKey(setting.key)] = it }
                    SettingType.Long -> setting.value.toLongOrNull()?.let { preferences[longPreferencesKey(setting.key)] = it }
                    SettingType.Boolean -> setting.value.toBooleanStrictOrNull()?.let { preferences[booleanPreferencesKey(setting.key)] = it }
                    SettingType.Float -> setting.value.toFloatOrNull()?.let { preferences[floatPreferencesKey(setting.key)] = it }
                    SettingType.Double -> setting.value.toDoubleOrNull()?.let { preferences[doublePreferencesKey(setting.key)] = it }
                    SettingType.TextSet -> preferences[stringSetPreferencesKey(setting.key)] = setting.values.toSet()
                }
            }
        }
    }

    companion object {
        /** Settings that describe this phone, not your data (for example when it last made a backup). */
        const val DEVICE_ONLY_PREFIX = "device_"
    }
}
