package app.daylo.feature.bills.presentation.di

import app.daylo.core.reminders.ReminderSource
import app.daylo.feature.bills.presentation.BillEditStore
import app.daylo.feature.bills.presentation.BillEditViewModel
import app.daylo.feature.bills.presentation.BillsStore
import app.daylo.feature.bills.presentation.BillsViewModel
import app.daylo.feature.bills.presentation.reminders.BillReminderSource
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val billsPresentationModule = module {
    single { BillReminderSource(get(), get(), get()) } bind ReminderSource::class

    factory { BillsStore(get(), get(), get()) }
    viewModel { BillsViewModel(get()) }

    viewModel { params ->
        BillEditViewModel(
            BillEditStore(
                billId = params.getOrNull<Long>(),
                getBill = get(),
                saveBill = get(),
                deleteBill = get(),
                clock = get(),
            ),
        )
    }
}
