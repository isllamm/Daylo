package app.daylo.feature.expenses.domain.rules

import app.daylo.core.common.Money
import app.daylo.core.common.sum
import app.daylo.feature.expenses.domain.model.CategoryShare
import app.daylo.feature.expenses.domain.model.DayExpenses
import app.daylo.feature.expenses.domain.model.Expense
import app.daylo.feature.expenses.domain.model.MonthSummary
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

/** The categories every new install starts with, in this order. Names are shown from strings by [key]. */
object BuiltInCategories {
    const val FOOD = "food"
    const val TRANSPORT = "transport"
    const val HOME = "home"
    const val FUN = "fun"
    const val BILLS = "bills"
    const val HEALTH = "health"

    data class Seed(val key: String, val englishName: String, val colorArgb: Long)

    val all = listOf(
        Seed(FOOD, "Food", 0xFFFF8A1F),
        Seed(TRANSPORT, "Transport", 0xFF6E86FF),
        Seed(HOME, "Home", 0xFFB98CFF),
        Seed(FUN, "Fun", 0xFFFF6B6B),
        Seed(BILLS, "Bills", 0xFFFFD23F),
        Seed(HEALTH, "Health", 0xFF2ED47A),
    )

    /** Colors offered for a new category: the app's section colors. */
    val colors = listOf(0xFFFF8A1F, 0xFF6E86FF, 0xFFB98CFF, 0xFFFF6B6B, 0xFFFFD23F, 0xFF2ED47A, 0xFF3CC8FF, 0xFFC5F05A)
}

object MonthMath {
    fun summarize(month: YearMonth, expenses: List<Expense>): MonthSummary {
        val inMonth = expenses.filter { it.date.yearMonth == month }
        val byCategory = inMonth.groupBy { it.categoryId }
            .map { (id, list) -> CategoryShare(id, list.map { it.amount }.sum()) }
            .sortedByDescending { it.total }
        val perDay = inMonth.groupBy { it.date }
        val byDay = (1..month.numberOfDays).map { day ->
            perDay[LocalDate(month.year, month.month, day)].orEmpty().map { it.amount }.sum()
        }
        val days = perDay.entries
            .sortedByDescending { it.key }
            .map { (date, list) -> DayExpenses(date, list.map { it.amount }.sum(), list) }
        return MonthSummary(month, inMonth.map { it.amount }.sum(), byCategory, byDay, days)
    }

    /** Whole percent of [part] in [total], so the legend can say "42%". */
    fun percent(part: Money, total: Money): Int =
        if (total.piasters <= 0) 0 else ((part.piasters * 100 + total.piasters / 2) / total.piasters).toInt()
}
