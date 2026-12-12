package app.daylo.core.database.di

import androidx.room3.Room
import androidx.room3.RoomDatabase
import app.daylo.core.database.AppDatabase
import app.daylo.core.database.DATABASE_NAME
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformDatabaseModule: Module = module {
    single<RoomDatabase.Builder<AppDatabase>> {
        val app = androidContext().applicationContext
        Room.databaseBuilder<AppDatabase>(app, app.getDatabasePath(DATABASE_NAME).absolutePath)
    }
}
