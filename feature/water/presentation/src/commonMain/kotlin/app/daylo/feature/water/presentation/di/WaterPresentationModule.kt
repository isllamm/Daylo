package app.daylo.feature.water.presentation.di

import app.daylo.core.reminders.ReminderSource
import app.daylo.feature.water.presentation.WaterSettingsStore
import app.daylo.feature.water.presentation.WaterSettingsViewModel
import app.daylo.feature.water.presentation.WaterStore
import app.daylo.feature.water.presentation.WaterViewModel
import app.daylo.feature.water.presentation.reminders.WaterReminderSource
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val waterPresentationModule = module {
    single { WaterReminderSource(get(), get(), get(), get()) } bind ReminderSource::class

    factory { WaterStore(get(), get(), get(), get(), get()) }
    viewModel { WaterViewModel(get()) }

    factory { WaterSettingsStore(get(), get(), get(), get()) }
    viewModel { WaterSettingsViewModel(get()) }
}
