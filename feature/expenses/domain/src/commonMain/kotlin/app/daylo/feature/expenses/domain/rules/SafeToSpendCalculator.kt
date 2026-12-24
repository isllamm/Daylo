package app.daylo.feature.expenses.domain.rules

import app.daylo.core.common.Money
import app.daylo.feature.expenses.domain.model.Expense
import app.daylo.feature.expenses.domain.model.SafeToSpendSummary
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Pure-Kotlin salary-cycle budget math using integer piasters only. */
object SafeToSpendCalculator {
    const val MIN_CYCLE_DAY = 1
    const val MAX_CYCLE_DAY = 28

    /** Returns the active `[cycleStart, cycleEnd]` (both inclusive) containing [today]. */
    fun cycleBounds(today: LocalDate, rawStartDay: Int): Pair<LocalDate, LocalDate> {
        val startDay = rawStartDay.coerceIn(MIN_CYCLE_DAY, MAX_CYCLE_DAY)
        val start = if (today.day >= startDay) {
            LocalDate(today.year, today.month, startDay)
        } else {
            val prev = today.minus(1, DateTimeUnit.MONTH)
            LocalDate(prev.year, prev.month, startDay)
        }
        val nextStart = start.plus(1, DateTimeUnit.MONTH)
        val end = nextStart.minus(1, DateTimeUnit.DAY)
        return start to end
    }

    fun compute(
        today: LocalDate,
        monthlyBudget: Money,
        cycleStartDay: Int,
        expenses: List<Expense>,
        reservedBills: Money = Money.Zero,
    ): SafeToSpendSummary {
        val (start, end) = cycleBounds(today, cycleStartDay)
        val totalDays = (start.daysUntil(end) + 1).coerceAtLeast(1)
        val dayOfCycle = (start.daysUntil(today) + 1).coerceIn(1, totalDays)
        val daysLeft = (today.daysUntil(end) + 1).coerceAtLeast(1)

        val inCycle = expenses.filter { it.date in start..end }
        val dailySpend = LongArray(dayOfCycle)
        var spentPiasters = 0L
        inCycle.forEach { expense ->
            spentPiasters += expense.amount.piasters
            val idx = start.daysUntil(expense.date)
            if (idx in 0 until dayOfCycle) {
                dailySpend[idx] += expense.amount.piasters
            }
        }
        val cumulative = mutableListOf<Long>()
        var running = 0L
        for (d in 0 until dayOfCycle) {
            running += dailySpend[d]
            cumulative += running
        }

        val spendablePool = (monthlyBudget.piasters - reservedBills.piasters).coerceAtLeast(0L)
        val remaining = (spendablePool - spentPiasters).coerceAtLeast(0L)
        val safeToday = Money(remaining / daysLeft.toLong())
        val idealByToday = (spendablePool * dayOfCycle.toLong()) / totalDays.toLong()
        val onTrack = spentPiasters <= idealByToday

        return SafeToSpendSummary(
            safeToday = safeToday,
            cycleSpent = Money(spentPiasters),
            monthlyBudget = monthlyBudget,
            reservedBills = reservedBills,
            dayOfCycle = dayOfCycle,
            totalDaysInCycle = totalDays,
            daysLeft = daysLeft,
            cycleStart = start,
            cycleEnd = end,
            onTrack = onTrack,
            dailyCumulativePiasters = cumulative,
        )
    }
}
