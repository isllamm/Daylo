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
import androidx.room3.Room
import app.daylo.core.common.DefaultAppDispatchers
import app.daylo.core.database.AppDatabase
import app.daylo.core.database.DATABASE_VERSION
import app.daylo.core.database.bill.BillEntity
import app.daylo.core.database.book.BookEntity
import app.daylo.core.database.buildDayloDatabase
import app.daylo.core.database.category.CategoryEntity
import app.daylo.core.database.expense.CapturedTransactionEntity
import app.daylo.core.database.expense.ExpenseEntity
import app.daylo.core.database.medicine.DoseLogEntity
import app.daylo.core.database.medicine.MedicineEntity
import app.daylo.core.database.medicine.MedicineScheduleEntity
import app.daylo.core.database.note.NoteEntity
import app.daylo.core.database.note.NoteTagEntity
import app.daylo.core.database.note.TagEntity
import app.daylo.core.database.prayer.PrayerLogEntity
import app.daylo.core.database.reminder.ReminderSnoozeEntity
import app.daylo.core.database.rituals.DailyTaskEntity
import app.daylo.core.database.rituals.FocusSessionEntity
import app.daylo.core.database.rituals.HabitEntity
import app.daylo.core.database.rituals.HabitLogEntity
import app.daylo.core.database.savings.SavingsEntryEntity
import app.daylo.core.database.savings.SavingsGoalEntity
import app.daylo.core.database.seed.DatabaseSeeder
import app.daylo.core.database.water.WaterEntryEntity
import app.daylo.core.database.workout.ExerciseEntity
import app.daylo.core.database.workout.WorkoutEntity
import app.daylo.core.database.workout.WorkoutSetEntity
import app.daylo.core.database.workout.WorkoutTemplateEntity
import app.daylo.core.datastore.SETTINGS_FILE_NAME
import app.daylo.core.datastore.SettingsFile
import app.daylo.core.datastore.createSettingsDataStore
import app.daylo.core.testing.TestAppClock
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime

/** A backup made on one phone comes back on another phone with nothing missing. */
class RoomBackupServiceTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 21, 30))
    private val phones = mutableListOf<Phone>()

    /** [seedsBills] adds a seeder that puts the built-in "bills" category back, as the expenses feature does. */
    private inner class Phone(seedsBills: Boolean = false) {
        val database: AppDatabase = Room.inMemoryDatabaseBuilder<AppDatabase>().buildDayloDatabase(Dispatchers.IO)
        val dao = database.backupDao()
        val settings: DataStore<Preferences> = createSettingsDataStore(
            SettingsFile(Files.createTempDirectory("daylo-backup").toFile().apply { deleteOnExit() }.resolve(SETTINGS_FILE_NAME).absolutePath),
        )
        private val seeders: Set<DatabaseSeeder> = if (!seedsBills) {
            emptySet()
        } else {
            setOf(
                object : DatabaseSeeder {
                    override suspend fun seed() {
                        database.categoryDao().insertMissing(
                            listOf(CategoryEntity(key = "bills", name = "Bills", icon = "bills", colorArgb = 0xFFFFD23F, sortOrder = 0)),
                        )
                    }
                },
            )
        }
        val backup = RoomBackupService(database, dao, settings, seeders, clock, DefaultAppDispatchers()).apply { rounds = 1_000 }

        suspend fun tables() = listOf(
            dao.categories(), dao.medicines(), dao.medicineSchedules(), dao.doseLogs(), dao.waterEntries(),
            dao.bills(), dao.expenses(), dao.capturedTransactions(), dao.savingsGoals(), dao.savingsEntries(),
            dao.books(), dao.notes(), dao.exercises(), dao.workouts(), dao.workoutTemplates(),
            dao.prayerLogs(), dao.dailyTasks(), dao.habits(), dao.focusSessions(),
            // Not counted as items: tags, their links, habit logs, and single sets.
            dao.tags(), dao.noteTags(), dao.habitLogs(), dao.workoutSets(),
        )

        suspend fun settingsMap(): Map<String, Any> = settings.data.first().asMap().mapKeys { it.key.name }

        init {
            phones += this
        }
    }

    @AfterTest
    fun closeDatabases() = phones.forEach { it.database.close() }

    @Test
    fun aBackupRestoresOnAnotherPhoneWithNothingMissing() = runTest {
        val android = Phone().apply { fillWithEverything() }
        val file = android.backup.export(PASSPHRASE)

        val iphone = Phone()
        iphone.settings.edit { it[stringPreferencesKey("device_only_thing")] = "iphone" }
        val restored = iphone.backup.restore(file, PASSPHRASE)

        assertEquals(android.tables(), iphone.tables())
        assertEquals(android.tables().dropLast(4).sumOf { it.size }, restored.itemCount)
        // The search index is rebuilt with the notes: one word finds the saved link again.
        assertEquals(listOf(1L), iphone.database.noteDao().observe("kotlin*", null).first().map { it.id })
        assertEquals(listOf(2L), iphone.database.noteDao().observe("سياره*", "home").first().map { it.id })
        assertEquals(clock.instant, restored.createdAt)

        val expectedSettings = android.settingsMap().filterKeys { !it.startsWith("device_") } + ("device_only_thing" to "iphone")
        assertEquals(expectedSettings, iphone.settingsMap())
    }

    @Test
    fun restoreReplacesWhatWasThereAndClearsSnoozes() = runTest {
        val source = Phone()
        source.dao.insertWaterEntries(listOf(WaterEntryEntity(id = 1, amountMl = 250, at = 1_000)))
        val file = source.backup.export(PASSPHRASE)

        val target = Phone().apply { fillWithEverything() }
        target.database.reminderSnoozeDao().put(ReminderSnoozeEntity("water:1|2026-12-10T09:00", "water:1", "2026-12-10T09:00", 5_000))
        target.backup.restore(file, PASSPHRASE)

        assertEquals(listOf(WaterEntryEntity(id = 1, amountMl = 250, at = 1_000)), target.dao.waterEntries())
        assertTrue(target.dao.bills().isEmpty())
        assertTrue(target.dao.categories().isEmpty())
        assertTrue(target.database.reminderSnoozeDao().all().isEmpty())
        // The file had no settings, so only this phone's own one is left.
        assertEquals(mapOf<String, Any>("device_last_backup_at" to 99L), target.settingsMap())
    }

    @Test
    fun wrongPassphraseChangesNothing() = runTest {
        val file = Phone().apply { fillWithEverything() }.backup.export(PASSPHRASE)
        val target = Phone()
        target.dao.insertWaterEntries(listOf(WaterEntryEntity(id = 9, amountMl = 500, at = 1)))

        val error = assertFailsWith<BackupException> { target.backup.restore(file, "not the passphrase") }
        assertEquals(BackupProblem.WrongPassphrase, error.problem)
        assertEquals(listOf(WaterEntryEntity(id = 9, amountMl = 500, at = 1)), target.dao.waterEntries())
    }

    @Test
    fun aChangedByteIsCaught() = runTest {
        val file = Phone().apply { fillWithEverything() }.backup.export(PASSPHRASE)
        val target = Phone()
        listOf(10, 20, file.size / 2, file.size - 1).forEach { index ->
            val changed = file.copyOf().also { it[index] = (it[index].toInt() xor 0x01).toByte() }
            val error = assertFailsWith<BackupException> { target.backup.restore(changed, PASSPHRASE) }
            assertTrue(error.problem in setOf(BackupProblem.WrongPassphrase, BackupProblem.Damaged), "byte $index gave ${error.problem}")
        }
    }

    @Test
    fun otherFilesAreNotBackups() = runTest {
        val phone = Phone()
        listOf(ByteArray(0), "hello".encodeToByteArray(), ByteArray(4_096) { it.toByte() }).forEach { bytes ->
            assertEquals(BackupProblem.NotABackup, assertFailsWith<BackupException> { phone.backup.restore(bytes, PASSPHRASE) }.problem)
        }
    }

    @Test
    fun aCutFileIsDamaged() = runTest {
        val file = Phone().backup.export(PASSPHRASE)
        val error = assertFailsWith<BackupException> { Phone().backup.restore(file.copyOf(30), PASSPHRASE) }
        assertEquals(BackupProblem.Damaged, error.problem)
    }

    @Test
    fun aBackupFromANewerAppIsRefused() = runTest {
        val json = """{"databaseVersion":${DATABASE_VERSION + 1},"createdAtMillis":0,"notes":[]}"""
        val file = BackupLock.lock(json.encodeToByteArray(), PASSPHRASE, rounds = 1_000)
        val error = assertFailsWith<BackupException> { Phone().backup.restore(file, PASSPHRASE) }
        assertEquals(BackupProblem.FromNewerApp, error.problem)
    }

    @Test
    fun brokenContentIsDamaged() = runTest {
        val notJson = BackupLock.lock("not json".encodeToByteArray(), PASSPHRASE, rounds = 1_000)
        assertEquals(BackupProblem.Damaged, assertFailsWith<BackupException> { Phone().backup.restore(notJson, PASSPHRASE) }.problem)

        // A dose for a medicine that is not in the file breaks a table rule; nothing may change.
        val orphan = """{"databaseVersion":$DATABASE_VERSION,"createdAtMillis":0,
            "doseLogs":[{"id":1,"medicineId":99,"scheduledDate":1,"scheduledMinute":480,"status":"taken","actedAt":1}]}"""
        val target = Phone()
        target.dao.insertWaterEntries(listOf(WaterEntryEntity(id = 3, amountMl = 100, at = 1)))
        val file = BackupLock.lock(orphan.encodeToByteArray(), PASSPHRASE, rounds = 1_000)
        assertEquals(BackupProblem.Damaged, assertFailsWith<BackupException> { target.backup.restore(file, PASSPHRASE) }.problem)
        assertEquals(1, target.dao.waterEntries().size)
    }

    @Test
    fun anOldFileWithoutNewTablesStillLoads() = runTest {
        // A phase 2 backup had no money tables at all.
        val json = """{"databaseVersion":2,"createdAtMillis":5,"waterEntries":[{"id":1,"amountMl":250,"at":7}]}"""
        val file = BackupLock.lock(json.encodeToByteArray(), PASSPHRASE, rounds = 1_000)
        val phone = Phone()
        val restored = phone.backup.restore(file, PASSPHRASE)
        assertEquals(1, restored.itemCount)
        assertEquals(Instant.fromEpochMilliseconds(5), restored.createdAt)
        assertTrue(phone.dao.bills().isEmpty())
    }

    @Test
    fun seedersPutBackWhatTheAppNeeds() = runTest {
        val file = Phone().backup.export(PASSPHRASE)
        val phone = Phone(seedsBills = true)
        phone.backup.restore(file, PASSPHRASE)
        assertEquals(listOf("bills"), phone.dao.categories().map { it.key })
    }

    @Test
    fun theSameDataLocksDifferentlyEachTime() = runTest {
        val phone = Phone().apply { fillWithEverything() }
        assertFalse(phone.backup.export(PASSPHRASE).contentEquals(phone.backup.export(PASSPHRASE)))
    }

    @Test
    fun shortPassphrasesAreRefused() = runTest {
        assertFailsWith<IllegalArgumentException> { Phone().backup.export("short") }
    }

    @Test
    fun theRealRoundCountWorks() = runTest {
        val plain = "Daylo".encodeToByteArray()
        val file = BackupLock.lock(plain, PASSPHRASE)
        assertContentEquals(byteArrayOf(0x00, 0x09, 0x27, 0xC0.toByte()), file.copyOfRange(8, 12)) // 600 000
        assertContentEquals(plain, BackupLock.unlock(file, PASSPHRASE))
    }

    @Test
    fun arabicPassphrasesWork() = runTest {
        val phone = Phone().apply { fillWithEverything() }
        val file = phone.backup.export("كلمة سر طويلة ١٢٣")
        Phone().backup.restore(file, "كلمة سر طويلة ١٢٣")
    }

    private suspend fun Phone.fillWithEverything() {
        dao.insertCategories(
            listOf(
                CategoryEntity(id = 1, key = "bills", name = "Bills", icon = "bills", colorArgb = 0xFFFFD23F, sortOrder = 0),
                CategoryEntity(id = 2, key = null, name = "قهوة", icon = "custom", colorArgb = 0xFF6E86FF, sortOrder = 1),
            ),
        )
        dao.insertMedicines(
            listOf(MedicineEntity(id = 1, name = "Vitamin D", dose = "1 pill", perDose = 1, stockCount = 30, refillAt = 5, startDate = 20_000, endDate = null, active = true, createdAt = 1, strongAlert = true)),
        )
        dao.insertMedicineSchedules(listOf(MedicineScheduleEntity(id = 1, medicineId = 1, minuteOfDay = 480, days = 127)))
        dao.insertDoseLogs(listOf(DoseLogEntity(id = 1, medicineId = 1, scheduledDate = 20_430, scheduledMinute = 480, status = "taken", actedAt = 2)))
        dao.insertWaterEntries(listOf(WaterEntryEntity(id = 1, amountMl = 250, at = 3), WaterEntryEntity(id = 2, amountMl = 500, at = 4)))
        dao.insertBills(
            listOf(
                BillEntity(
                    id = 1, name = "Internet", amountPiasters = 45_000, kind = "bill", cycle = "monthly", everyDays = 30, anchorDay = 15,
                    nextDue = 20_437, remindDaysBefore = 1, remindMinute = 540, active = true, createdAt = 5,
                ),
            ),
        )
        dao.insertExpenses(
            listOf(
                ExpenseEntity(id = 1, amountPiasters = 45_000, categoryId = 1, note = "Internet", date = 20_420, billId = 1, createdAt = 6),
                ExpenseEntity(id = 2, amountPiasters = 3_550, categoryId = 2, note = "", date = 20_430, billId = null, createdAt = 7),
            ),
        )
        dao.insertSavingsGoals(listOf(SavingsGoalEntity(id = 1, name = "Laptop", targetPiasters = 6_000_000, deadline = 20_600, createdAt = 8)))
        dao.insertSavingsEntries(
            listOf(
                SavingsEntryEntity(id = 1, goalId = 1, amountPiasters = 50_000, at = 9, note = ""),
                SavingsEntryEntity(id = 2, goalId = 1, amountPiasters = -10_000, at = 10, note = ""),
            ),
        )
        dao.insertBooks(
            listOf(
                BookEntity(
                    id = 1, title = "Meditations", author = "Marcus Aurelius", status = "reading", totalPages = 254, currentPage = 112,
                    rating = null, startedOn = 20_400, finishedOn = null, createdAt = 11, updatedAt = 12,
                ),
            ),
        )
        dao.insertNotes(
            listOf(
                NoteEntity(
                    id = 1, kind = "link", title = "Navigation 3", body = "", url = "https://kotlinlang.org/docs/nav3", pinned = true,
                    createdAt = 13, updatedAt = 14, searchText = "navigation 3 kotlinlang org docs nav3 kmp",
                ),
                NoteEntity(
                    id = 2, kind = "note", title = "صيانة السيارة", body = "فحص الفرامل", url = "", pinned = false,
                    createdAt = 15, updatedAt = 16, searchText = "صيانه السياره سياره فحص الفرامل فرامل home",
                ),
            ),
        )
        dao.insertTags(listOf(TagEntity(id = 1, name = "kmp"), TagEntity(id = 2, name = "home")))
        dao.insertNoteTags(listOf(NoteTagEntity(noteId = 1, tagId = 1, position = 0), NoteTagEntity(noteId = 2, tagId = 2, position = 0)))
        val day = 1_765_400_000_000L
        dao.insertExercises(
            listOf(
                ExerciseEntity(id = 1, name = "Bench press", type = "weight", createdAt = day, updatedAt = day),
                ExerciseEntity(id = 2, name = "بلانك", type = "time", createdAt = day, updatedAt = day),
            ),
        )
        dao.insertWorkouts(listOf(WorkoutEntity(id = 1, startedAt = day, endedAt = day + 2_880_000), WorkoutEntity(id = 2, startedAt = day + 86_400_000, endedAt = null)))
        dao.insertWorkoutSets(
            listOf(
                WorkoutSetEntity(workoutId = 1, exerciseId = 1, reps = 10, weightGrams = 62_500, seconds = null, doneAt = day + 600_000),
                WorkoutSetEntity(workoutId = 1, exerciseId = 2, reps = null, weightGrams = null, seconds = 45, doneAt = day + 900_000),
                WorkoutSetEntity(workoutId = 2, exerciseId = 1, reps = 8, weightGrams = 65_000, seconds = null, doneAt = day + 86_500_000),
            ),
        )
        dao.insertPrayerLogs(listOf(PrayerLogEntity(id = 1, date = 20_430, prayer = "Fajr", prayedAt = 17)))
        dao.insertCapturedTransactions(
            listOf(
                CapturedTransactionEntity(
                    id = 1, dedupeKey = "cib:1", provider = "CIB", merchant = "Starbucks",
                    amountPiasters = 11_500, suggestedCategoryKey = "food", date = 20_430, capturedAt = 18,
                ),
            ),
        )
        dao.insertDailyTasks(listOf(DailyTaskEntity(id = 1, title = "Review deck", date = 20_430, anchorPrayer = "Dhuhr", createdAt = 19)))
        dao.insertHabits(listOf(HabitEntity(id = 1, name = "Morning Adhkar", weeklyTarget = 7, createdAt = 20)))
        dao.insertHabitLogs(listOf(HabitLogEntity(id = 1, habitId = 1, date = 20_430, loggedAt = 21)))
        dao.insertFocusSessions(listOf(FocusSessionEntity(id = 1, label = "Deep work", durationMinutes = 25, date = 20_430, completedAt = 22)))
        dao.insertWorkoutTemplates(listOf(WorkoutTemplateEntity(id = 1, name = "Push Day", exerciseIdsCsv = "1,2", createdAt = 23)))
        settings.edit {
            it[stringPreferencesKey("language")] = "Arabic"
            it[intPreferencesKey("water_goal_ml")] = 3_000
            it[booleanPreferencesKey("water_reminders_on")] = true
            it[longPreferencesKey("some_long")] = 1L shl 40
            it[floatPreferencesKey("some_float")] = 0.1f
            it[doublePreferencesKey("some_double")] = 2.5
            it[stringSetPreferencesKey("some_set")] = setOf("b", "a")
            it[longPreferencesKey("device_last_backup_at")] = 99
        }
    }

    private companion object {
        const val PASSPHRASE = "correct horse battery staple"
    }
}
