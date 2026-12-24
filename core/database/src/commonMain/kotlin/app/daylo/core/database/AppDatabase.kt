package app.daylo.core.database

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.daylo.core.database.backup.BackupDao
import app.daylo.core.database.bill.BillDao
import app.daylo.core.database.bill.BillEntity
import app.daylo.core.database.book.BookDao
import app.daylo.core.database.book.BookEntity
import app.daylo.core.database.category.CategoryDao
import app.daylo.core.database.category.CategoryEntity
import app.daylo.core.database.expense.CapturedTransactionDao
import app.daylo.core.database.expense.CapturedTransactionEntity
import app.daylo.core.database.expense.ExpenseDao
import app.daylo.core.database.expense.ExpenseEntity
import app.daylo.core.database.medicine.DoseLogDao
import app.daylo.core.database.medicine.DoseLogEntity
import app.daylo.core.database.medicine.MedicineDao
import app.daylo.core.database.medicine.MedicineEntity
import app.daylo.core.database.medicine.MedicineScheduleEntity
import app.daylo.core.database.note.NoteDao
import app.daylo.core.database.note.NoteEntity
import app.daylo.core.database.note.NoteFtsEntity
import app.daylo.core.database.note.NoteTagEntity
import app.daylo.core.database.note.TagEntity
import app.daylo.core.database.prayer.PrayerLogDao
import app.daylo.core.database.prayer.PrayerLogEntity
import app.daylo.core.database.reminder.ReminderSnoozeDao
import app.daylo.core.database.reminder.ReminderSnoozeEntity
import app.daylo.core.database.rituals.DailyTaskEntity
import app.daylo.core.database.rituals.FocusSessionEntity
import app.daylo.core.database.rituals.HabitEntity
import app.daylo.core.database.rituals.HabitLogEntity
import app.daylo.core.database.rituals.RitualsDao
import app.daylo.core.database.savings.SavingsDao
import app.daylo.core.database.savings.SavingsEntryEntity
import app.daylo.core.database.savings.SavingsGoalEntity
import app.daylo.core.database.water.WaterDao
import app.daylo.core.database.water.WaterEntryEntity
import app.daylo.core.database.workout.ExerciseEntity
import app.daylo.core.database.workout.WorkoutDao
import app.daylo.core.database.workout.WorkoutEntity
import app.daylo.core.database.workout.WorkoutSetEntity
import app.daylo.core.database.workout.WorkoutTemplateDao
import app.daylo.core.database.workout.WorkoutTemplateEntity
import kotlin.coroutines.CoroutineContext

/**
 * The one database for the whole app.
 * Every version bump needs a migration and a schema file in core/database/schemas.
 * Tables are also written to backup files as JSON: give new columns a default value in Kotlin,
 * so backups made before the column existed still load.
 */
@Database(
    entities = [
        CategoryEntity::class,
        MedicineEntity::class,
        MedicineScheduleEntity::class,
        DoseLogEntity::class,
        WaterEntryEntity::class,
        ReminderSnoozeEntity::class,
        ExpenseEntity::class,
        BillEntity::class,
        SavingsGoalEntity::class,
        SavingsEntryEntity::class,
        BookEntity::class,
        NoteEntity::class,
        NoteFtsEntity::class,
        TagEntity::class,
        NoteTagEntity::class,
        ExerciseEntity::class,
        WorkoutEntity::class,
        WorkoutSetEntity::class,
        PrayerLogEntity::class,
        CapturedTransactionEntity::class,
        DailyTaskEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        FocusSessionEntity::class,
        WorkoutTemplateEntity::class,
    ],
    version = DATABASE_VERSION,
    exportSchema = true,
    autoMigrations = [
        // Version 2 (phase 2) only adds tables: medicine, schedules, dose history, water and snoozes.
        AutoMigration(from = 1, to = 2),
        // Version 3 (phase 3) only adds tables: expenses, bills and savings.
        AutoMigration(from = 2, to = 3),
        // Version 4 (phase 4) only adds tables: books, notes with their search index, and tags.
        AutoMigration(from = 3, to = 4),
        // Version 5 (phase 5) only adds tables: exercises, workouts and their sets.
        AutoMigration(from = 4, to = 5),
        // Version 6 (phase 6) only adds a column: the receipt photo of an expense.
        AutoMigration(from = 5, to = 6),
        // Version 7 adds the strong-alert flag for alarm-style medicine reminders.
        AutoMigration(from = 6, to = 7),
        // Version 8 adds prayer_log for daily prayer tracking.
        AutoMigration(from = 7, to = 8),
        // Version 9 adds captured_tx, daily_task, habit, habit_log, focus_session, and workout_template.
        AutoMigration(from = 8, to = 9),
    ],
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun medicineDao(): MedicineDao
    abstract fun doseLogDao(): DoseLogDao
    abstract fun waterDao(): WaterDao
    abstract fun reminderSnoozeDao(): ReminderSnoozeDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun billDao(): BillDao
    abstract fun savingsDao(): SavingsDao
    abstract fun bookDao(): BookDao
    abstract fun noteDao(): NoteDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun workoutTemplateDao(): WorkoutTemplateDao
    abstract fun prayerLogDao(): PrayerLogDao
    abstract fun capturedTransactionDao(): CapturedTransactionDao
    abstract fun ritualsDao(): RitualsDao
    abstract fun backupDao(): BackupDao
}

// Room's compiler writes the actual objects for each platform.
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

const val DATABASE_NAME = "daylo.db"

/** Raise it with every schema change. Backup files remember it, so a newer backup is never loaded into older tables. */
const val DATABASE_VERSION = 9

/** Same driver and threads on every platform: the bundled SQLite, queries off the main thread. */
fun RoomDatabase.Builder<AppDatabase>.buildDayloDatabase(queryContext: CoroutineContext): AppDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(queryContext)
        .build()
