package app.daylo.feature.today.presentation.di

import app.daylo.feature.today.presentation.TodayStore
import app.daylo.feature.today.presentation.TodayViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val todayPresentationModule = module {
    factory { TodayStore(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { TodayViewModel(get()) }
}
