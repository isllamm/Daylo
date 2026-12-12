package app.daylo.core.lock.di

import app.daylo.core.lock.DeviceLock
import app.daylo.core.lock.IosDeviceLock
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformLockModule: Module = module {
    single<DeviceLock> { IosDeviceLock(text = get()) }
}
