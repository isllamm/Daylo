package app.daylo.feature.savings.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.savings.domain.usecase.DeleteSavingsEntryUseCase
import app.daylo.feature.savings.domain.usecase.MoveMoneyUseCase
import app.daylo.feature.savings.domain.usecase.ObserveSavingsEntriesUseCase
import app.daylo.feature.savings.domain.usecase.ObserveSavingsGoalUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.toLocalDateTime

class SavingsGoalStore(
    private val goalId: Long,
    private val observeGoal: ObserveSavingsGoalUseCase,
    private val observeEntries: ObserveSavingsEntriesUseCase,
    private val moveMoney: MoveMoneyUseCase,
    private val deleteEntry: DeleteSavingsEntryUseCase,
    private val clock: AppClock,
) : BaseUdfStore<SavingsGoalState, SavingsGoalIntent, SavingsGoalEffect>(SavingsGoalState(today = clock.today())) {

    override fun onStart(scope: CoroutineScope) {
        combine(observeGoal(goalId), observeEntries(goalId)) { goal, entries ->
            val zone = clock.timeZone()
            goal to entries.map { SavingsHistoryRow(it.id, it.amount, it.at.toLocalDateTime(zone).date) }
        }
            .onEach { (goal, history) -> reduce { copy(loading = false, goal = goal, history = history) } }
            .launchIn(scope)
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
                deleteEntry(entryId)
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

class SavingsGoalViewModel(store: SavingsGoalStore) :
    UdfViewModel<SavingsGoalState, SavingsGoalIntent, SavingsGoalEffect>(store)
