package app.daylo.shared.di

import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform

/** Starts the global Koin container once for iOS. */
fun initIosKoin(): Koin = KoinPlatform.getKoinOrNull() ?: startKoin {
    modules(appModules())
}.koin
