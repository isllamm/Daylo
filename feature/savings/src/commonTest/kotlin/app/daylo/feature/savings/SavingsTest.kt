package app.daylo.feature.savings

import app.daylo.core.common.Money
import app.daylo.feature.savings.domain.GoalDraft
import app.daylo.feature.savings.domain.GoalError
import app.daylo.feature.savings.domain.MoveError
import app.daylo.feature.savings.domain.MoveMoney
import app.daylo.feature.savings.domain.SaveGoal
import app.daylo.feature.savings.domain.SavingsEntry
import app.daylo.feature.savings.domain.SavingsGoal
import app.daylo.feature.savings.domain.SavingsMath
import app.daylo.feature.savings.domain.SavingsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class SavingsTest {
    private val repository = RecordingSavings()
    private val today = LocalDate(2026, 12, 10)

    @Test
    fun progressStopsAtTheTarget() {
        val goal = goal(saved = Money.pounds(1_500), target = Money.pounds(1_000))
        assertEquals(1f, goal.progress)
        assertEquals(Money.Zero, goal.remaining)
        assertTrue(goal.reached)
        assertEquals(42, SavingsMath.percent(goal(saved = Money(42_499), target = Money.pounds(1_000))))
    }

    @Test
    fun perMonthCountsThisMonthAndRoundsUp() {
        // 1 000 left, December to February is 3 months: 333.34 each.
        val goal = goal(saved = Money.Zero, target = Money.pounds(1_000), deadline = LocalDate(2027, 2, 1))
        assertEquals(Money(33_334), SavingsMath.perMonth(goal, today))
        // Due this month: all of it now.
        assertEquals(Money.pounds(1_000), SavingsMath.perMonth(goal.copy(deadline = LocalDate(2026, 12, 31)), today))
    }

    @Test
    fun noPerMonthWithoutADateOrAfterIt() {
        val goal = goal(saved = Money.Zero, target = Money.pounds(1_000))
        assertNull(SavingsMath.perMonth(goal, today))
        assertNull(SavingsMath.perMonth(goal.copy(deadline = LocalDate(2026, 12, 9)), today))
        assertNull(SavingsMath.perMonth(goal.copy(saved = Money.pounds(1_000), deadline = LocalDate(2027, 6, 1)), today))
    }

    @Test
    fun aGoalNeedsANameAndATarget() = runTest {
        val save = SaveGoal(repository)
        assertEquals(setOf(GoalError.NameMissing, GoalError.TargetMissing), save(null, GoalDraft(" ", null, null)))
        assertEquals(emptySet(), save(null, GoalDraft(" Laptop ", Money.pounds(60_000), null)))
        assertEquals(listOf("Laptop"), repository.goalNames)
    }

    @Test
    fun youCannotTakeOutMoreThanIsSaved() = runTest {
        val move = MoveMoney(repository)
        repository.saved = Money.pounds(300)
        assertEquals(MoveError.AmountMissing, move(1, null, takeOut = false))
        assertEquals(MoveError.AmountMissing, move(1, Money.Zero, takeOut = true))
        assertEquals(MoveError.NotEnoughSaved, move(1, Money.pounds(301), takeOut = true))
        assertNull(move(1, Money.pounds(300), takeOut = true))
        assertNull(move(1, Money.pounds(500), takeOut = false))
        assertEquals(listOf(Money.pounds(-300), Money.pounds(500)), repository.entries)
    }

    private fun goal(saved: Money, target: Money, deadline: LocalDate? = null) =
        SavingsGoal(id = 1, name = "Laptop", target = target, deadline = deadline, saved = saved)

    private class RecordingSavings : SavingsRepository {
        var saved = Money.Zero
        val goalNames = mutableListOf<String>()
        val entries = mutableListOf<Money>()

        override fun observeGoals(): Flow<List<SavingsGoal>> = emptyFlow()
        override fun observeGoal(id: Long): Flow<SavingsGoal?> = emptyFlow()
        override fun observeEntries(goalId: Long): Flow<List<SavingsEntry>> = emptyFlow()
        override suspend fun goal(id: Long): SavingsGoal = SavingsGoal(id, "Laptop", Money.pounds(1_000), null, saved)
        override suspend fun saveGoal(id: Long?, name: String, target: Money, deadline: LocalDate?): Long {
            goalNames += name
            return 1
        }
        override suspend fun deleteGoal(id: Long) = Unit
        override suspend fun addEntry(goalId: Long, amount: Money, note: String) {
            entries += amount
        }
        override suspend fun deleteEntry(id: Long) = Unit
    }
}
