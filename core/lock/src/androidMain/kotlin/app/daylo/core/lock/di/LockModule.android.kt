package app.daylo.core.lock.di

import app.daylo.core.lock.DeviceLock
import app.daylo.core.lock.android.AndroidDeviceLock
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformLockModule: Module = module {
    single<DeviceLock> { AndroidDeviceLock(context = androidContext(), text = get()) }
}
