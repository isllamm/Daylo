package app.daylo.core.backup.di

import app.daylo.core.backup.BackupFiles
import app.daylo.core.backup.BackupService
import app.daylo.core.backup.BackupSettings
import app.daylo.core.backup.DataStoreBackupSettings
import app.daylo.core.backup.FileKitBackupFiles
import app.daylo.core.backup.RoomBackupService
import app.daylo.core.database.seed.DatabaseSeeder
import org.koin.dsl.module

val backupModule = module {
    factory<BackupFiles> { FileKitBackupFiles() }
    single<BackupSettings> { DataStoreBackupSettings(get()) }
    single<BackupService> {
        RoomBackupService(
            database = get(),
            dao = get(),
            dataStore = get(),
            seeders = getAll<DatabaseSeeder>().toSet(),
            clock = get(),
            dispatchers = get(),
        )
    }
}
