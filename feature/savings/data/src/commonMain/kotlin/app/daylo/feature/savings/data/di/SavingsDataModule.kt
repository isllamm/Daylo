package app.daylo.feature.savings.data.di

import app.daylo.feature.savings.api.SavingsAssistantApi
import app.daylo.feature.savings.data.api.SavingsAssistantApiImpl
import app.daylo.feature.savings.data.repository.RoomSavingsRepository
import app.daylo.feature.savings.domain.repository.SavingsRepository
import app.daylo.feature.savings.domain.usecase.DeleteGoalUseCase
import app.daylo.feature.savings.domain.usecase.DeleteSavingsEntryUseCase
import app.daylo.feature.savings.domain.usecase.GetSavingsGoalUseCase
import app.daylo.feature.savings.domain.usecase.MoveMoneyUseCase
import app.daylo.feature.savings.domain.usecase.ObserveSavingsEntriesUseCase
import app.daylo.feature.savings.domain.usecase.ObserveSavingsGoalUseCase
import app.daylo.feature.savings.domain.usecase.ObserveSavingsGoalsUseCase
import app.daylo.feature.savings.domain.usecase.SaveGoalUseCase
import org.koin.dsl.module

val savingsDataModule = module {
    single<SavingsRepository> { RoomSavingsRepository(get(), get()) }
    factory<SavingsAssistantApi> { SavingsAssistantApiImpl(get()) }

    factory { ObserveSavingsGoalsUseCase(get()) }
    factory { ObserveSavingsGoalUseCase(get()) }
    factory { ObserveSavingsEntriesUseCase(get()) }
    factory { GetSavingsGoalUseCase(get()) }
    factory { SaveGoalUseCase(get()) }
    factory { DeleteGoalUseCase(get()) }
    factory { MoveMoneyUseCase(get()) }
    factory { DeleteSavingsEntryUseCase(get()) }
}
