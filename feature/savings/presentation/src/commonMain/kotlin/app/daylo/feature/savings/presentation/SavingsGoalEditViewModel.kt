package app.daylo.feature.savings.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.savings.domain.model.GoalDraft
import app.daylo.feature.savings.domain.usecase.DeleteGoalUseCase
import app.daylo.feature.savings.domain.usecase.GetSavingsGoalUseCase
import app.daylo.feature.savings.domain.usecase.SaveGoalUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus

class SavingsGoalEditStore(
    private val goalId: Long?,
    private val getGoal: GetSavingsGoalUseCase,
    private val saveGoal: SaveGoalUseCase,
    private val deleteGoal: DeleteGoalUseCase,
    clock: AppClock,
) : BaseUdfStore<SavingsGoalEditState, SavingsGoalEditIntent, SavingsGoalEditEffect>(
    clock.today().let { today ->
        SavingsGoalEditState(isNew = goalId == null, today = today, deadline = today.plus(6, DateTimeUnit.MONTH))
    },
) {
    override fun onStart(scope: CoroutineScope) {
        if (goalId == null) reduce { copy(loading = false) } else scope.launch { load(goalId) }
    }

    private suspend fun load(id: Long) {
        val goal = getGoal(id)
        reduce {
            if (goal == null) {
                copy(loading = false, isNew = true)
            } else {
                copy(
                    loading = false,
                    formVersion = formVersion + 1,
                    name = goal.name,
                    target = goal.target,
                    hasDeadline = goal.deadline != null,
                    deadline = goal.deadline ?: deadline,
                )
            }
        }
    }

    override suspend fun handle(intent: SavingsGoalEditIntent) {
        when (intent) {
            is SavingsGoalEditIntent.Name -> edit { copy(name = intent.text) }
            is SavingsGoalEditIntent.Target -> edit { copy(target = intent.amount) }
            is SavingsGoalEditIntent.HasDeadline -> reduce { copy(hasDeadline = intent.on, dateExpanded = false) }
            is SavingsGoalEditIntent.Deadline -> reduce { copy(deadline = intent.date) }
            is SavingsGoalEditIntent.ExpandDate -> reduce { copy(dateExpanded = intent.expanded) }
            SavingsGoalEditIntent.Save -> save()
            SavingsGoalEditIntent.Delete -> reduce { copy(confirmDelete = true) }
            SavingsGoalEditIntent.CancelDelete -> reduce { copy(confirmDelete = false) }
            SavingsGoalEditIntent.ConfirmDelete -> {
                if (goalId == null) return
                deleteGoal(goalId)
                send(SavingsGoalEditEffect.Deleted)
            }
            SavingsGoalEditIntent.Back -> send(SavingsGoalEditEffect.Back)
        }
    }

    /** Once errors show, they update as you type, so they go away when fixed. */
    private fun edit(change: SavingsGoalEditState.() -> SavingsGoalEditState) = reduce {
        val next = change()
        if (next.errors.isEmpty()) next else next.copy(errors = saveGoal.check(next.draft()))
    }

    private suspend fun save() {
        val current = state.value
        if (current.saving || current.loading) return
        reduce { copy(saving = true) }
        val errors = saveGoal(goalId, current.draft())
        reduce { copy(saving = false, errors = errors) }
        if (errors.isEmpty()) send(SavingsGoalEditEffect.Saved)
    }
}

class SavingsGoalEditViewModel(store: SavingsGoalEditStore) :
    UdfViewModel<SavingsGoalEditState, SavingsGoalEditIntent, SavingsGoalEditEffect>(store)

private fun SavingsGoalEditState.draft() = GoalDraft(name, target, if (hasDeadline) deadline else null)
