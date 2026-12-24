package app.daylo.feature.rituals.data.di

import app.daylo.feature.rituals.api.RitualsToday
import app.daylo.feature.rituals.data.api.RitualsTodayImpl
import app.daylo.feature.rituals.data.repository.RoomRitualsRepository
import app.daylo.feature.rituals.domain.repository.RitualsRepository
import app.daylo.feature.rituals.domain.usecase.AddDailyTaskUseCase
import app.daylo.feature.rituals.domain.usecase.AddHabitUseCase
import app.daylo.feature.rituals.domain.usecase.CarryOverUnfinishedTasksUseCase
import app.daylo.feature.rituals.domain.usecase.DeleteDailyTaskUseCase
import app.daylo.feature.rituals.domain.usecase.DeleteHabitUseCase
import app.daylo.feature.rituals.domain.usecase.ObserveDailyTasksUseCase
import app.daylo.feature.rituals.domain.usecase.ObserveFocusMinutesUseCase
import app.daylo.feature.rituals.domain.usecase.ObserveFocusSessionsUseCase
import app.daylo.feature.rituals.domain.usecase.ObserveHabitsProgressUseCase
import app.daylo.feature.rituals.domain.usecase.ObserveUnfinishedTasksUseCase
import app.daylo.feature.rituals.domain.usecase.RecordFocusSessionUseCase
import app.daylo.feature.rituals.domain.usecase.ToggleDailyTaskUseCase
import app.daylo.feature.rituals.domain.usecase.ToggleHabitTodayUseCase
import org.koin.dsl.module

val ritualsDataModule = module {
    single<RitualsRepository> { RoomRitualsRepository(get(), get()) }
    single<RitualsToday> { RitualsTodayImpl(get(), get()) }

    factory { ObserveDailyTasksUseCase(get()) }
    factory { ObserveUnfinishedTasksUseCase(get()) }
    factory { AddDailyTaskUseCase(get()) }
    factory { ToggleDailyTaskUseCase(get()) }
    factory { CarryOverUnfinishedTasksUseCase(get()) }
    factory { DeleteDailyTaskUseCase(get()) }
    factory { ObserveHabitsProgressUseCase(get()) }
    factory { AddHabitUseCase(get()) }
    factory { ToggleHabitTodayUseCase(get()) }
    factory { DeleteHabitUseCase(get()) }
    factory { ObserveFocusSessionsUseCase(get()) }
    factory { ObserveFocusMinutesUseCase(get()) }
    factory { RecordFocusSessionUseCase(get()) }
}
