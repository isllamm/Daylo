package app.daylo.core.ai.di

import app.daylo.core.ai.AiHttpTransport
import app.daylo.core.ai.AiKeyStorage
import app.daylo.core.ai.android.AndroidAiHttpTransport
import app.daylo.core.ai.android.AndroidAiKeyStorage
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformAiModule: Module = module {
    single<AiHttpTransport> { AndroidAiHttpTransport() }
    single<AiKeyStorage> { AndroidAiKeyStorage(androidContext()) }
}
