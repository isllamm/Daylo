package app.daylo.feature.today.data.di

import app.daylo.feature.today.data.repository.TodayNotificationGatewayImpl
import app.daylo.feature.today.domain.repository.TodayNotificationGateway
import app.daylo.feature.today.domain.usecase.AddWaterFromTodayUseCase
import app.daylo.feature.today.domain.usecase.CarryOverTasksToTomorrowUseCase
import app.daylo.feature.today.domain.usecase.CheckTodayNotificationsUseCase
import app.daylo.feature.today.domain.usecase.ConfirmCaptureFromTodayUseCase
import app.daylo.feature.today.domain.usecase.DismissCaptureFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ObserveHiddenModulesUseCase
import app.daylo.feature.today.domain.usecase.ObserveReadingNowUseCase
import app.daylo.feature.today.domain.usecase.ObserveTodayDashboardUseCase
import app.daylo.feature.today.domain.usecase.PayBillFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ReadPagesFromTodayUseCase
import app.daylo.feature.today.domain.usecase.RequestTodayNotificationsUseCase
import app.daylo.feature.today.domain.usecase.TakeDoseFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ToggleHomeModuleUseCase
import app.daylo.feature.today.domain.usecase.TogglePrayerFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ToggleTaskFromTodayUseCase
import org.koin.dsl.module

val todayDataModule = module {
    single<TodayNotificationGateway> { TodayNotificationGatewayImpl(get()) }

    factory { ObserveTodayDashboardUseCase(get(), get(), get(), get(), get(), get()) }
    factory { ObserveReadingNowUseCase(get()) }
    factory { TakeDoseFromTodayUseCase(get()) }
    factory { AddWaterFromTodayUseCase(get()) }
    factory { PayBillFromTodayUseCase(get()) }
    factory { ReadPagesFromTodayUseCase(get()) }
    factory { TogglePrayerFromTodayUseCase(get()) }
    factory { ToggleTaskFromTodayUseCase(get()) }
    factory { CarryOverTasksToTomorrowUseCase(get()) }
    factory { ConfirmCaptureFromTodayUseCase(get()) }
    factory { DismissCaptureFromTodayUseCase(get()) }
    factory { ObserveHiddenModulesUseCase(get()) }
    factory { ToggleHomeModuleUseCase(get()) }
    factory { CheckTodayNotificationsUseCase(get()) }
    factory { RequestTodayNotificationsUseCase(get()) }
}
