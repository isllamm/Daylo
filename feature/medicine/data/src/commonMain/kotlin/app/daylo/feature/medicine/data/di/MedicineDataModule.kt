package app.daylo.feature.medicine.data.di

import app.daylo.feature.medicine.api.MedicineAssistantApi
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.medicine.data.api.MedicineAssistantApiImpl
import app.daylo.feature.medicine.data.api.MedicineTodayProvider
import app.daylo.feature.medicine.data.repository.MedicineNotificationGatewayImpl
import app.daylo.feature.medicine.data.repository.RoomMedicineRepository
import app.daylo.feature.medicine.domain.repository.MedicineNotificationGateway
import app.daylo.feature.medicine.domain.repository.MedicineRepository
import app.daylo.feature.medicine.domain.usecase.AddStockUseCase
import app.daylo.feature.medicine.domain.usecase.AnswerDoseUseCase
import app.daylo.feature.medicine.domain.usecase.CheckMedicineNotificationsUseCase
import app.daylo.feature.medicine.domain.usecase.DeleteMedicineUseCase
import app.daylo.feature.medicine.domain.usecase.GetMedicineUseCase
import app.daylo.feature.medicine.domain.usecase.ObserveDoseRecordsUseCase
import app.daylo.feature.medicine.domain.usecase.ObserveMedicinesUseCase
import app.daylo.feature.medicine.domain.usecase.RequestMedicineNotificationsUseCase
import app.daylo.feature.medicine.domain.usecase.SaveMedicineUseCase
import org.koin.dsl.module

val medicineDataModule = module {
    single<MedicineRepository> { RoomMedicineRepository(get(), get(), get()) }
    single<MedicineNotificationGateway> { MedicineNotificationGatewayImpl(get()) }
    factory<MedicineToday> { MedicineTodayProvider(get(), get()) }
    factory<MedicineAssistantApi> { MedicineAssistantApiImpl(get(), get(), get(), get()) }

    factory { ObserveMedicinesUseCase(get()) }
    factory { ObserveDoseRecordsUseCase(get()) }
    factory { GetMedicineUseCase(get()) }
    factory { AnswerDoseUseCase(get(), get(), get()) }
    factory { SaveMedicineUseCase(get(), get()) }
    factory { DeleteMedicineUseCase(get()) }
    factory { AddStockUseCase(get()) }
    factory { CheckMedicineNotificationsUseCase(get()) }
    factory { RequestMedicineNotificationsUseCase(get()) }
}
