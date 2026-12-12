package app.daylo.core.database.di

import androidx.room3.Room
import androidx.room3.RoomDatabase
import app.daylo.core.common.documentsDirectoryPath
import app.daylo.core.database.AppDatabase
import app.daylo.core.database.DATABASE_NAME
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformDatabaseModule: Module = module {
    single<RoomDatabase.Builder<AppDatabase>> {
        Room.databaseBuilder<AppDatabase>(name = "${documentsDirectoryPath()}/$DATABASE_NAME")
    }
}
