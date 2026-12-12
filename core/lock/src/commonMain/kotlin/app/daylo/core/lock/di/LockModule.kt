package app.daylo.core.lock.di

import app.daylo.core.lock.AppLock
import app.daylo.core.lock.AppLockSettings
import app.daylo.core.lock.DataStoreAppLockSettings
import org.koin.core.module.Module
import org.koin.dsl.module

expect val platformLockModule: Module

val lockModule = module {
    single<AppLockSettings> { DataStoreAppLockSettings(get()) }
    single { AppLock(settings = get(), device = get(), clock = get()) }
}
