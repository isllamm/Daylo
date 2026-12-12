package app.daylo.feature.savings.domain.rules

import app.daylo.core.common.Money
import app.daylo.feature.savings.domain.model.SavingsGoal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.yearMonth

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
