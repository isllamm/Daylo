package app.daylo.feature.savings.presentation

import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.common.today
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.savings.domain.GoalDraft
import app.daylo.feature.savings.domain.GoalError
import app.daylo.feature.savings.domain.SaveGoal
import app.daylo.feature.savings.domain.SavingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

data class SavingsGoalEditState(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    /** Changes when a saved goal loads, so the text boxes refill. */
    val formVersion: Int = 0,
    val name: String = "",
    val target: Money? = null,
    val hasDeadline: Boolean = false,
    val deadline: LocalDate,
    val today: LocalDate,
    val dateExpanded: Boolean = false,
    val errors: Set<GoalError> = emptySet(),
    val saving: Boolean = false,
    val confirmDelete: Boolean = false,
)

sealed interface SavingsGoalEditIntent {
    data class Name(val text: String) : SavingsGoalEditIntent
    data class Target(val amount: Money?) : SavingsGoalEditIntent
    data class HasDeadline(val on: Boolean) : SavingsGoalEditIntent
    data class Deadline(val date: LocalDate) : SavingsGoalEditIntent
    data class ExpandDate(val expanded: Boolean) : SavingsGoalEditIntent
    data object Save : SavingsGoalEditIntent
    data object Delete : SavingsGoalEditIntent
    data object ConfirmDelete : SavingsGoalEditIntent
    data object CancelDelete : SavingsGoalEditIntent
    data object Back : SavingsGoalEditIntent
}

sealed interface SavingsGoalEditEffect {
    data object Saved : SavingsGoalEditEffect
    data object Deleted : SavingsGoalEditEffect
    data object Back : SavingsGoalEditEffect
}

@AssistedInject
class SavingsGoalEditViewModel(
    @Assisted private val goalId: Long?,
    private val repository: SavingsRepository,
    private val saveGoal: SaveGoal,
    clock: AppClock,
) : MviViewModel<SavingsGoalEditState, SavingsGoalEditIntent, SavingsGoalEditEffect>(
    clock.today().let { today ->
        SavingsGoalEditState(isNew = goalId == null, today = today, deadline = today.plus(6, DateTimeUnit.MONTH))
    },
) {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class, binding = binding<ManualViewModelAssistedFactory>())
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(goalId: Long?): SavingsGoalEditViewModel
    }

    init {
        if (goalId == null) reduce { copy(loading = false) } else viewModelScope.launch { load(goalId) }
    }

    private suspend fun load(id: Long) {
        val goal = repository.goal(id)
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
                repository.deleteGoal(goalId)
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

private fun SavingsGoalEditState.draft() = GoalDraft(name, target, if (hasDeadline) deadline else null)
