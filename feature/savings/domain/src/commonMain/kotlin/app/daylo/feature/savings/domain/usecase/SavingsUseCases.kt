package app.daylo.feature.savings.domain.usecase

import app.daylo.core.common.Money
import app.daylo.feature.savings.domain.model.GoalDraft
import app.daylo.feature.savings.domain.model.GoalError
import app.daylo.feature.savings.domain.model.MoveError
import app.daylo.feature.savings.domain.model.SavingsEntry
import app.daylo.feature.savings.domain.model.SavingsGoal
import app.daylo.feature.savings.domain.repository.SavingsRepository
import kotlinx.coroutines.flow.Flow

class ObserveSavingsGoalsUseCase(private val repository: SavingsRepository) {
    operator fun invoke(): Flow<List<SavingsGoal>> = repository.observeGoals()
}

class ObserveSavingsGoalUseCase(private val repository: SavingsRepository) {
    operator fun invoke(id: Long): Flow<SavingsGoal?> = repository.observeGoal(id)
}

class ObserveSavingsEntriesUseCase(private val repository: SavingsRepository) {
    operator fun invoke(goalId: Long): Flow<List<SavingsEntry>> = repository.observeEntries(goalId)
}

class GetSavingsGoalUseCase(private val repository: SavingsRepository) {
    suspend operator fun invoke(id: Long): SavingsGoal? = repository.goal(id)
}

class SaveGoalUseCase(private val repository: SavingsRepository) {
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

class DeleteGoalUseCase(private val repository: SavingsRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteGoal(id)
}

/** Puts money in or takes it out. You can't take out more than is saved. */
class MoveMoneyUseCase(private val repository: SavingsRepository) {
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

class DeleteSavingsEntryUseCase(private val repository: SavingsRepository) {
    suspend operator fun invoke(entryId: Long) = repository.deleteEntry(entryId)
}
