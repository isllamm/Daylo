package app.daylo.core.datastore.di

import app.daylo.core.common.documentsDirectoryPath
import app.daylo.core.datastore.SETTINGS_FILE_NAME
import app.daylo.core.datastore.SettingsFile
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformDataStoreModule: Module = module {
    single { SettingsFile("${documentsDirectoryPath()}/$SETTINGS_FILE_NAME") }
}
