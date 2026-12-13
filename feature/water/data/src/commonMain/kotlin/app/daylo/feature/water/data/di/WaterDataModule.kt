package app.daylo.feature.water.data.di

import app.daylo.feature.water.api.WaterAssistantApi
import app.daylo.feature.water.api.WaterToday
import app.daylo.feature.water.data.api.WaterAssistantApiImpl
import app.daylo.feature.water.data.api.WaterTodayProvider
import app.daylo.feature.water.data.repository.WaterDataRepository
import app.daylo.feature.water.data.repository.WaterNotificationGatewayImpl
import app.daylo.feature.water.domain.repository.WaterNotificationGateway
import app.daylo.feature.water.domain.repository.WaterRepository
import app.daylo.feature.water.domain.usecase.AddWaterUseCase
import app.daylo.feature.water.domain.usecase.CheckWaterNotificationsUseCase
import app.daylo.feature.water.domain.usecase.DeleteWaterEntryUseCase
import app.daylo.feature.water.domain.usecase.ObserveWaterEntriesUseCase
import app.daylo.feature.water.domain.usecase.ObserveWaterSettingsUseCase
import app.daylo.feature.water.domain.usecase.RequestWaterNotificationsUseCase
import app.daylo.feature.water.domain.usecase.UpdateWaterSettingsUseCase
import org.koin.dsl.module

val waterDataModule = module {
    single<WaterRepository> { WaterDataRepository(get(), get()) }
    single<WaterNotificationGateway> { WaterNotificationGatewayImpl(get()) }
    factory<WaterToday> { WaterTodayProvider(get(), get()) }
    factory<WaterAssistantApi> { WaterAssistantApiImpl(get(), get()) }

    factory { ObserveWaterEntriesUseCase(get()) }
    factory { ObserveWaterSettingsUseCase(get()) }
    factory { AddWaterUseCase(get(), get()) }
    factory { DeleteWaterEntryUseCase(get()) }
    factory { UpdateWaterSettingsUseCase(get()) }
    factory { CheckWaterNotificationsUseCase(get()) }
    factory { RequestWaterNotificationsUseCase(get()) }
}
