package app.daylo.feature.prayer.presentation.di

import app.daylo.core.reminders.ReminderSource
import app.daylo.feature.prayer.presentation.PrayerStore
import app.daylo.feature.prayer.presentation.PrayerViewModel
import app.daylo.feature.prayer.presentation.reminders.PrayerReminderSource
import app.daylo.feature.prayer.presentation.settings.PrayerSettingsStore
import app.daylo.feature.prayer.presentation.settings.PrayerSettingsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val prayerPresentationModule = module {
    factory { PrayerStore(get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { PrayerViewModel(get()) }

    factory { PrayerSettingsStore(get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { PrayerSettingsViewModel(get()) }

    single { PrayerReminderSource(get(), get(), get(), get()) } bind ReminderSource::class
}
