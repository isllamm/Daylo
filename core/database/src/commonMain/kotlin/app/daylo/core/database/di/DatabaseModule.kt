package app.daylo.core.database.di

import androidx.room3.RoomDatabase
import app.daylo.core.common.AppDispatchers
import app.daylo.core.database.AppDatabase
import app.daylo.core.database.buildDayloDatabase
import org.koin.core.module.Module
import org.koin.dsl.module

expect val platformDatabaseModule: Module

val databaseModule = module {
    single { get<RoomDatabase.Builder<AppDatabase>>().buildDayloDatabase(get<AppDispatchers>().io) }
    factory { get<AppDatabase>().categoryDao() }
    factory { get<AppDatabase>().medicineDao() }
    factory { get<AppDatabase>().doseLogDao() }
    factory { get<AppDatabase>().waterDao() }
    factory { get<AppDatabase>().reminderSnoozeDao() }
    factory { get<AppDatabase>().expenseDao() }
    factory { get<AppDatabase>().billDao() }
    factory { get<AppDatabase>().savingsDao() }
    factory { get<AppDatabase>().bookDao() }
    factory { get<AppDatabase>().noteDao() }
    factory { get<AppDatabase>().workoutDao() }
    factory { get<AppDatabase>().workoutTemplateDao() }
    factory { get<AppDatabase>().prayerLogDao() }
    factory { get<AppDatabase>().capturedTransactionDao() }
    factory { get<AppDatabase>().ritualsDao() }
    factory { get<AppDatabase>().backupDao() }
}
