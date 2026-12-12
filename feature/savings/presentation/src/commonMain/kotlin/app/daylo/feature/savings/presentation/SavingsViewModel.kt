package app.daylo.feature.savings.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.savings.domain.rules.SavingsMath
import app.daylo.feature.savings.domain.usecase.MoveMoneyUseCase
import app.daylo.feature.savings.domain.usecase.ObserveSavingsGoalsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class SavingsStore(
    private val observeGoals: ObserveSavingsGoalsUseCase,
    private val moveMoney: MoveMoneyUseCase,
    clock: AppClock,
) : BaseUdfStore<SavingsState, SavingsIntent, SavingsEffect>(SavingsState(today = clock.today())) {

    override fun onStart(scope: CoroutineScope) {
        observeGoals()
            .onEach { goals -> reduce { copy(loading = false, goals = goals) } }
            .launchIn(scope)
    }

    override suspend fun handle(intent: SavingsIntent) {
        when (intent) {
            SavingsIntent.Add -> send(SavingsEffect.Add)
            is SavingsIntent.Open -> send(SavingsEffect.Open(intent.goalId))
            is SavingsIntent.QuickAdd -> quickAdd(intent.goalId)
        }
    }

    private suspend fun quickAdd(goalId: Long) {
        if (goalId in state.value.adding) return
        val name = state.value.goals.firstOrNull { it.id == goalId }?.name ?: return
        reduce { copy(adding = adding + goalId) }
        val error = moveMoney(goalId, SavingsMath.QUICK_ADD, takeOut = false)
        reduce { copy(adding = adding - goalId) }
        if (error == null) send(SavingsEffect.Added(name))
    }
}

class SavingsViewModel(store: SavingsStore) :
    UdfViewModel<SavingsState, SavingsIntent, SavingsEffect>(store)
