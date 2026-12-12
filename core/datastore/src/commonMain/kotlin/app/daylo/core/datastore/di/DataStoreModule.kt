package app.daylo.core.datastore.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import app.daylo.core.common.settings.SettingsRepository
import app.daylo.core.datastore.DataStoreSettingsRepository
import app.daylo.core.datastore.createSettingsDataStore
import org.koin.core.module.Module
import org.koin.dsl.module

expect val platformDataStoreModule: Module

val dataStoreModule = module {
    single<DataStore<Preferences>> { createSettingsDataStore(get()) }
    single<SettingsRepository> { DataStoreSettingsRepository(get()) }
}
