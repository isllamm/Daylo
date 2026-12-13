package app.daylo.feature.bills.data.di

import app.daylo.feature.bills.api.BillsAssistantApi
import app.daylo.feature.bills.api.BillsToday
import app.daylo.feature.bills.data.api.BillsAssistantApiImpl
import app.daylo.feature.bills.data.api.BillsTodayProvider
import app.daylo.feature.bills.data.repository.RoomBillRepository
import app.daylo.feature.bills.domain.repository.BillRepository
import app.daylo.feature.bills.domain.usecase.DeleteBillUseCase
import app.daylo.feature.bills.domain.usecase.GetBillUseCase
import app.daylo.feature.bills.domain.usecase.MarkBillPaidUseCase
import app.daylo.feature.bills.domain.usecase.ObserveBillsUseCase
import app.daylo.feature.bills.domain.usecase.SaveBillUseCase
import org.koin.dsl.module

val billsDataModule = module {
    single<BillRepository> { RoomBillRepository(get(), get(), get(), get()) }
    factory<BillsToday> { BillsTodayProvider(get(), get()) }
    factory<BillsAssistantApi> { BillsAssistantApiImpl(get(), get()) }

    factory { ObserveBillsUseCase(get()) }
    factory { GetBillUseCase(get()) }
    factory { SaveBillUseCase(get()) }
    factory { DeleteBillUseCase(get()) }
    factory { MarkBillPaidUseCase(get(), get()) }
}
