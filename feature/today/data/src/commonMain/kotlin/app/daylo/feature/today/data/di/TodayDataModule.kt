package app.daylo.feature.today.data.di

import app.daylo.feature.today.data.repository.TodayNotificationGatewayImpl
import app.daylo.feature.today.domain.repository.TodayNotificationGateway
import app.daylo.feature.today.domain.usecase.AddWaterFromTodayUseCase
import app.daylo.feature.today.domain.usecase.CheckTodayNotificationsUseCase
import app.daylo.feature.today.domain.usecase.ObserveReadingNowUseCase
import app.daylo.feature.today.domain.usecase.ObserveTodayDashboardUseCase
import app.daylo.feature.today.domain.usecase.PayBillFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ReadPagesFromTodayUseCase
import app.daylo.feature.today.domain.usecase.RequestTodayNotificationsUseCase
import app.daylo.feature.today.domain.usecase.TakeDoseFromTodayUseCase
import org.koin.dsl.module

val todayDataModule = module {
    single<TodayNotificationGateway> { TodayNotificationGatewayImpl(get()) }

    factory { ObserveTodayDashboardUseCase(get(), get(), get(), get(), get()) }
    factory { ObserveReadingNowUseCase(get()) }
    factory { TakeDoseFromTodayUseCase(get()) }
    factory { AddWaterFromTodayUseCase(get()) }
    factory { PayBillFromTodayUseCase(get()) }
    factory { ReadPagesFromTodayUseCase(get()) }
    factory { CheckTodayNotificationsUseCase(get()) }
    factory { RequestTodayNotificationsUseCase(get()) }
}
