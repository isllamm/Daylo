package app.daylo.core.database

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.daylo.core.database.category.CategoryDao
import app.daylo.core.database.category.CategoryEntity
import app.daylo.core.database.medicine.DoseLogDao
import app.daylo.core.database.medicine.DoseLogEntity
import app.daylo.core.database.medicine.MedicineDao
import app.daylo.core.database.medicine.MedicineEntity
import app.daylo.core.database.medicine.MedicineScheduleEntity
import app.daylo.core.database.reminder.ReminderSnoozeDao
import app.daylo.core.database.reminder.ReminderSnoozeEntity
import app.daylo.core.database.water.WaterDao
import app.daylo.core.database.water.WaterEntryEntity
import kotlin.coroutines.CoroutineContext

/**
 * The one database for the whole app.
 * Every version bump needs a migration and a schema file in core/database/schemas.
 */
@Database(
    entities = [
        CategoryEntity::class,
        MedicineEntity::class,
        MedicineScheduleEntity::class,
        DoseLogEntity::class,
        WaterEntryEntity::class,
        ReminderSnoozeEntity::class,
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [
        // Version 2 (phase 2) only adds tables: medicine, schedules, dose history, water and snoozes.
        AutoMigration(from = 1, to = 2),
    ],
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun medicineDao(): MedicineDao
    abstract fun doseLogDao(): DoseLogDao
    abstract fun waterDao(): WaterDao
    abstract fun reminderSnoozeDao(): ReminderSnoozeDao
}

// Room's compiler writes the actual objects for each platform.
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

const val DATABASE_NAME = "daylo.db"

/** Same driver and threads on every platform: the bundled SQLite, queries off the main thread. */
fun RoomDatabase.Builder<AppDatabase>.buildDayloDatabase(queryContext: CoroutineContext): AppDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(queryContext)
        .build()
