package app.daylo.core.ai.di

import app.daylo.core.ai.AiHttpTransport
import app.daylo.core.ai.AiKeyStorage
import app.daylo.core.ai.jvm.InMemoryAiKeyStorage
import app.daylo.core.ai.jvm.JvmAiHttpTransport
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformAiModule: Module = module {
    single<AiHttpTransport> { JvmAiHttpTransport() }
    single<AiKeyStorage> { InMemoryAiKeyStorage() }
}
