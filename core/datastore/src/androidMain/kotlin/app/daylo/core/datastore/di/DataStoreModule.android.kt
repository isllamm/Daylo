package app.daylo.core.datastore.di

import app.daylo.core.datastore.SETTINGS_FILE_NAME
import app.daylo.core.datastore.SettingsFile
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformDataStoreModule: Module = module {
    single {
        SettingsFile(androidContext().applicationContext.filesDir.resolve("datastore/$SETTINGS_FILE_NAME").absolutePath)
    }
}
