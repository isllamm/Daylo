package app.daylo.core.ai.di

import app.daylo.core.ai.AiHttpTransport
import app.daylo.core.ai.AiKeyStorage
import app.daylo.core.ai.ios.IosAiHttpTransport
import app.daylo.core.ai.ios.IosAiKeyStorage
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformAiModule: Module = module {
    single<AiHttpTransport> { IosAiHttpTransport() }
    single<AiKeyStorage> { IosAiKeyStorage() }
}
