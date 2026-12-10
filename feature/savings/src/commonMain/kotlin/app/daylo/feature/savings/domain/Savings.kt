package app.daylo.feature.savings.domain

import app.daylo.core.common.Money
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.yearMonth
import kotlin.time.Instant

data class SavingsGoal(
    val id: Long,
    val name: String,
    val target: Money,
    val deadline: LocalDate?,
    val saved: Money,
) {
    val progress: Float get() = if (target.piasters <= 0) 0f else (saved.piasters.toFloat() / target.piasters).coerceIn(0f, 1f)
    val remaining: Money get() = Money((target.piasters - saved.piasters).coerceAtLeast(0))
    val reached: Boolean get() = target.piasters > 0 && saved >= target
}

/** Money put in (positive [amount]) or taken out (negative). */
data class SavingsEntry(val id: Long, val goalId: Long, val amount: Money, val at: Instant, val note: String)

data class GoalDraft(val name: String, val target: Money?, val deadline: LocalDate?)

enum class GoalError { NameMissing, TargetMissing }

enum class MoveError { AmountMissing, NotEnoughSaved }

interface SavingsRepository {
    fun observeGoals(): Flow<List<SavingsGoal>>

    fun observeGoal(id: Long): Flow<SavingsGoal?>

    /** Newest first. */
    fun observeEntries(goalId: Long): Flow<List<SavingsEntry>>

    suspend fun goal(id: Long): SavingsGoal?

    suspend fun saveGoal(id: Long?, name: String, target: Money, deadline: LocalDate?): Long

    /** Deletes the goal and its history. */
    suspend fun deleteGoal(id: Long)

    suspend fun addEntry(goalId: Long, amount: Money, note: String)

    suspend fun deleteEntry(id: Long)
}

object SavingsMath {
    /** The quick "+ 500" button on each goal. */
    val QUICK_ADD = Money.pounds(500)

    /**
     * How much to put in each month, counting this month, to reach the goal by its date.
     * Null when there is no date, the goal is reached, or the date has passed.
     */
    fun perMonth(goal: SavingsGoal, today: LocalDate): Money? {
        val deadline = goal.deadline ?: return null
        if (goal.reached || deadline < today) return null
        val months = today.yearMonth.monthsUntil(deadline.yearMonth) + 1
        val remaining = goal.remaining.piasters
        return Money((remaining + months - 1) / months)
    }

    /** Whole percent, for "42%". */
    fun percent(goal: SavingsGoal): Int = (goal.progress * 100).toInt()
}

@Inject
class SaveGoal(private val repository: SavingsRepository) {
    fun check(draft: GoalDraft): Set<GoalError> = buildSet {
        if (draft.name.isBlank()) add(GoalError.NameMissing)
        if (draft.target == null || draft.target.piasters <= 0) add(GoalError.TargetMissing)
    }

    suspend operator fun invoke(id: Long?, draft: GoalDraft): Set<GoalError> {
        val errors = check(draft)
        if (errors.isNotEmpty()) return errors
        repository.saveGoal(id, draft.name.trim(), draft.target!!, draft.deadline)
        return emptySet()
    }
}

/** Puts money in or takes it out. You can't take out more than is saved. */
@Inject
class MoveMoney(private val repository: SavingsRepository) {
    suspend operator fun invoke(goalId: Long, amount: Money?, takeOut: Boolean): MoveError? {
        if (amount == null || amount.piasters <= 0) return MoveError.AmountMissing
        if (takeOut) {
            val saved = repository.goal(goalId)?.saved ?: Money.Zero
            if (amount > saved) return MoveError.NotEnoughSaved
        }
        repository.addEntry(goalId, if (takeOut) -amount else amount, note = "")
        return null
    }
}
