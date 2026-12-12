package app.daylo.feature.medicine.presentation.di

import app.daylo.core.reminders.ReminderSource
import app.daylo.feature.medicine.domain.repository.RefillAlert
import app.daylo.feature.medicine.presentation.MedicineDetailStore
import app.daylo.feature.medicine.presentation.MedicineDetailViewModel
import app.daylo.feature.medicine.presentation.MedicineEditStore
import app.daylo.feature.medicine.presentation.MedicineEditViewModel
import app.daylo.feature.medicine.presentation.MedicineStore
import app.daylo.feature.medicine.presentation.MedicineViewModel
import app.daylo.feature.medicine.presentation.reminders.MedicineReminderSource
import app.daylo.feature.medicine.presentation.reminders.NotificationRefillAlert
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val medicinePresentationModule = module {
    single<RefillAlert> { NotificationRefillAlert(get(), get(), get()) }
    single { MedicineReminderSource(get(), get(), get()) } bind ReminderSource::class

    factory { MedicineStore(get(), get(), get(), get(), get(), get()) }
    viewModel { MedicineViewModel(get()) }

    viewModel { params ->
        MedicineDetailViewModel(
            MedicineDetailStore(
                medicineId = params.get<Long>(),
                observeMedicines = get(),
                observeDoseRecords = get(),
                addStock = get(),
                deleteMedicine = get(),
                clock = get(),
            ),
        )
    }

    viewModel { params ->
        MedicineEditViewModel(
            MedicineEditStore(
                medicineId = params.getOrNull<Long>(),
                getMedicine = get(),
                saveMedicine = get(),
            ),
        )
    }
}
