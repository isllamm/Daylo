package app.daylo.feature.savings.domain.repository

import app.daylo.core.common.Money
import app.daylo.feature.savings.domain.model.SavingsEntry
import app.daylo.feature.savings.domain.model.SavingsGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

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
