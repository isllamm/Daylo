package app.daylo.feature.expenses.domain

import app.daylo.core.common.Money
import app.daylo.feature.expenses.domain.model.Expense
import app.daylo.feature.expenses.domain.rules.SafeToSpendCalculator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class SafeToSpendCalculatorTest {
    @Test
    fun calculatesCrossMonthPaydayCycleBounds() {
        val (s1, e1) = SafeToSpendCalculator.cycleBounds(LocalDate(2026, 12, 24), rawStartDay = 25)
        assertEquals(LocalDate(2026, 11, 25), s1)
        assertEquals(LocalDate(2026, 12, 24), e1)

        val (s2, e2) = SafeToSpendCalculator.cycleBounds(LocalDate(2026, 12, 25), rawStartDay = 25)
        assertEquals(LocalDate(2026, 12, 25), s2)
        assertEquals(LocalDate(2027, 1, 24), e2)
    }

    @Test
    fun dividesRemainingBudgetOverDaysLeftAndTracksPace() {
        val expenses = listOf(
            Expense(1, Money.pounds(1000), 1, "Groceries", LocalDate(2026, 12, 1), null),
            Expense(2, Money.pounds(500), 1, "Fuel", LocalDate(2026, 12, 5), null),
        )
        val summary = SafeToSpendCalculator.compute(
            today = LocalDate(2026, 12, 10),
            monthlyBudget = Money.pounds(10_000),
            cycleStartDay = 1,
            expenses = expenses,
            reservedBills = Money.pounds(2_000),
        )
        // Pool = 8,000; spent = 1,500; remaining = 6,500 across 22 days (Dec 10..31 inclusive) = 295.45
        assertEquals(Money.pounds(1_500), summary.cycleSpent)
        assertEquals(22, summary.daysLeft)
        assertEquals(Money(650_000L / 22L), summary.safeToday)
        assertTrue(summary.onTrack)
        assertEquals(10, summary.dailyCumulativePiasters.size)
        assertEquals(150_000L, summary.dailyCumulativePiasters.last())
    }

    @Test
    fun marksOffTrackWhenOverspent() {
        val expenses = listOf(
            Expense(1, Money.pounds(6000), 1, "Shopping", LocalDate(2026, 12, 2), null),
        )
        val summary = SafeToSpendCalculator.compute(
            today = LocalDate(2026, 12, 5),
            monthlyBudget = Money.pounds(9_000),
            cycleStartDay = 1,
            expenses = expenses,
        )
        assertFalse(summary.onTrack)
    }
}
