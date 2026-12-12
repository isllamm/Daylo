package app.daylo.core.common.di

import app.daylo.core.common.AppClock
import app.daylo.core.common.AppDispatchers
import app.daylo.core.common.DefaultAppDispatchers
import app.daylo.core.common.SystemAppClock
import org.koin.dsl.module

val commonModule = module {
    single<AppClock> { SystemAppClock() }
    single<AppDispatchers> { DefaultAppDispatchers() }
}
