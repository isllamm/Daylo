package app.daylo.feature.savings.presentation

import app.daylo.core.common.Money
import app.daylo.feature.savings.domain.model.GoalError
import app.daylo.feature.savings.domain.model.MoveError
import app.daylo.feature.savings.domain.model.SavingsGoal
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
