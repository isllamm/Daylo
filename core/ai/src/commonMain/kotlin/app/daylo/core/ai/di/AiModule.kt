package app.daylo.core.ai.di

import app.daylo.core.ai.AiClient
import app.daylo.core.ai.AiConfigRepository
import app.daylo.core.ai.DataStoreAiConfigRepository
import app.daylo.core.ai.DefaultAiApiKey
import app.daylo.core.ai.GeminiAiClient
import org.koin.core.module.Module
import org.koin.dsl.module

expect val platformAiModule: Module

val aiModule = module {
    single<AiConfigRepository> {
        DataStoreAiConfigRepository(get(), get(), getOrNull<DefaultAiApiKey>() ?: DefaultAiApiKey())
    }
    single<AiClient> { GeminiAiClient(get(), get(), get()) }
}
