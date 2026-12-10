package app.daylo.feature.savings.presentation

import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.common.today
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.savings.domain.MoveError
import app.daylo.feature.savings.domain.MoveMoney
import app.daylo.feature.savings.domain.SavingsGoal
import app.daylo.feature.savings.domain.SavingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime

/** One line of a goal's history. [amount] is negative when money was taken out. */
data class SavingsHistoryRow(val id: Long, val amount: Money, val date: LocalDate)

data class SavingsGoalState(
    val loading: Boolean = true,
    val today: LocalDate,
    /** Null after loading means the goal was deleted. */
    val goal: SavingsGoal? = null,
    val history: List<SavingsHistoryRow> = emptyList(),
    val amount: Money? = null,
    /** Changes after money moved, so the amount box empties. */
    val formVersion: Int = 0,
    val error: MoveError? = null,
    val moving: Boolean = false,
    /** The history line waiting for "Remove" to be confirmed. */
    val confirmRemove: Long? = null,
)

sealed interface SavingsGoalIntent {
    data class Amount(val amount: Money?) : SavingsGoalIntent
    data object PutIn : SavingsGoalIntent
    data object TakeOut : SavingsGoalIntent
    data class AskRemove(val entryId: Long) : SavingsGoalIntent
    data object ConfirmRemove : SavingsGoalIntent
    data object CancelRemove : SavingsGoalIntent
    data object Edit : SavingsGoalIntent
    data object Back : SavingsGoalIntent
}

sealed interface SavingsGoalEffect {
    data class Moved(val goalName: String, val takenOut: Boolean) : SavingsGoalEffect
    data object Edit : SavingsGoalEffect
    data object Back : SavingsGoalEffect
}

@AssistedInject
class SavingsGoalViewModel(
    @Assisted private val goalId: Long,
    private val repository: SavingsRepository,
    private val moveMoney: MoveMoney,
    clock: AppClock,
) : MviViewModel<SavingsGoalState, SavingsGoalIntent, SavingsGoalEffect>(SavingsGoalState(today = clock.today())) {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class, binding = binding<ManualViewModelAssistedFactory>())
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(goalId: Long): SavingsGoalViewModel
    }

    init {
        combine(repository.observeGoal(goalId), repository.observeEntries(goalId)) { goal, entries ->
            val zone = clock.timeZone()
            goal to entries.map { SavingsHistoryRow(it.id, it.amount, it.at.toLocalDateTime(zone).date) }
        }
            .onEach { (goal, history) -> reduce { copy(loading = false, goal = goal, history = history) } }
            .launchIn(viewModelScope)
    }

    override suspend fun handle(intent: SavingsGoalIntent) {
        when (intent) {
            is SavingsGoalIntent.Amount -> reduce { copy(amount = intent.amount, error = null) }
            SavingsGoalIntent.PutIn -> move(takeOut = false)
            SavingsGoalIntent.TakeOut -> move(takeOut = true)
            is SavingsGoalIntent.AskRemove -> reduce { copy(confirmRemove = intent.entryId) }
            SavingsGoalIntent.CancelRemove -> reduce { copy(confirmRemove = null) }
            SavingsGoalIntent.ConfirmRemove -> {
                val entryId = state.value.confirmRemove ?: return
                reduce { copy(confirmRemove = null) }
                repository.deleteEntry(entryId)
            }
            SavingsGoalIntent.Edit -> send(SavingsGoalEffect.Edit)
            SavingsGoalIntent.Back -> send(SavingsGoalEffect.Back)
        }
    }

    private suspend fun move(takeOut: Boolean) {
        val current = state.value
        if (current.moving) return
        reduce { copy(moving = true) }
        val error = moveMoney(goalId, current.amount, takeOut)
        reduce {
            if (error == null) {
                copy(moving = false, amount = null, error = null, formVersion = formVersion + 1)
            } else {
                copy(moving = false, error = error)
            }
        }
        if (error == null) send(SavingsGoalEffect.Moved(current.goal?.name.orEmpty(), takeOut))
    }
}
