package app.daylo.feature.rituals.presentation.di

import app.daylo.feature.rituals.presentation.RitualsStore
import app.daylo.feature.rituals.presentation.RitualsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val ritualsPresentationModule = module {
    factory {
        RitualsStore(
            get(), get(), get(), get(), get(), get(), get(),
            get(), get(), get(), get(), get(), get(), get(),
        )
    }
    viewModel { RitualsViewModel(get()) }
}
