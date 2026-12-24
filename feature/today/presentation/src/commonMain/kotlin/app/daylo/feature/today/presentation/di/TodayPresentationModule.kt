package app.daylo.feature.today.presentation.di

import app.daylo.feature.today.presentation.TodayStore
import app.daylo.feature.today.presentation.TodayViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val todayPresentationModule = module {
    factory {
        TodayStore(
            clock = get(),
            observeDashboard = get(),
            observeReadingNow = get(),
            observeHiddenModules = get(),
            toggleHomeModule = get(),
            togglePrayer = get(),
            toggleTask = get(),
            carryOverTasks = get(),
            confirmCapture = get(),
            dismissCapture = get(),
            takeDose = get(),
            addWater = get(),
            payBill = get(),
            readPages = get(),
            checkNotifications = get(),
            requestNotifications = get(),
        )
    }
    viewModel { TodayViewModel(get()) }
}
