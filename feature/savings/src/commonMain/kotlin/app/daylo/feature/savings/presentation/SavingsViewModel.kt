package app.daylo.feature.savings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.savings.domain.MoveMoney
import app.daylo.feature.savings.domain.SavingsGoal
import app.daylo.feature.savings.domain.SavingsMath
import app.daylo.feature.savings.domain.SavingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

data class SavingsState(
    val loading: Boolean = true,
    val today: LocalDate,
    val goals: List<SavingsGoal> = emptyList(),
    /** A quick add is being saved; its button waits. */
    val adding: Set<Long> = emptySet(),
)

sealed interface SavingsIntent {
    data object Add : SavingsIntent
    data class Open(val goalId: Long) : SavingsIntent
    data class QuickAdd(val goalId: Long) : SavingsIntent
}

sealed interface SavingsEffect {
    data object Add : SavingsEffect
    data class Open(val goalId: Long) : SavingsEffect
    data class Added(val goalName: String) : SavingsEffect
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class SavingsViewModel(
    repository: SavingsRepository,
    private val moveMoney: MoveMoney,
    clock: AppClock,
) : MviViewModel<SavingsState, SavingsIntent, SavingsEffect>(SavingsState(today = clock.today())) {
    init {
        repository.observeGoals()
            .onEach { goals -> reduce { copy(loading = false, goals = goals) } }
            .launchIn(viewModelScope)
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
