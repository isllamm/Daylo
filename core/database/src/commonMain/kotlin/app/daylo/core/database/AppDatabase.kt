package app.daylo.core.database

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.daylo.core.database.category.CategoryDao
import app.daylo.core.database.category.CategoryEntity
import kotlin.coroutines.CoroutineContext

/**
 * The one database for the whole app.
 * Every version bump needs a migration and a schema file in core/database/schemas.
 */
@Database(entities = [CategoryEntity::class], version = 1, exportSchema = true)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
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
