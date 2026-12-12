package app.daylo.feature.savings.presentation.di

import app.daylo.feature.savings.presentation.SavingsGoalEditStore
import app.daylo.feature.savings.presentation.SavingsGoalEditViewModel
import app.daylo.feature.savings.presentation.SavingsGoalStore
import app.daylo.feature.savings.presentation.SavingsGoalViewModel
import app.daylo.feature.savings.presentation.SavingsStore
import app.daylo.feature.savings.presentation.SavingsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val savingsPresentationModule = module {
    factory { SavingsStore(get(), get(), get()) }
    viewModel { SavingsViewModel(get()) }

    viewModel { params ->
        SavingsGoalViewModel(
            SavingsGoalStore(
                goalId = params.get<Long>(),
                observeGoal = get(),
                observeEntries = get(),
                moveMoney = get(),
                deleteEntry = get(),
                clock = get(),
            ),
        )
    }

    viewModel { params ->
        SavingsGoalEditViewModel(
            SavingsGoalEditStore(
                goalId = params.getOrNull<Long>(),
                getGoal = get(),
                saveGoal = get(),
                deleteGoal = get(),
                clock = get(),
            ),
        )
    }
}
