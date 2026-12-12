package app.daylo.feature.expenses.domain.model

import app.daylo.core.common.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/** An expense category. Built-in ones have a [key] (shown in the app's language); ones you add keep [name]. */
data class Category(val id: Long, val key: String?, val name: String, val colorArgb: Long)

data class Expense(
    val id: Long,
    val amount: Money,
    val categoryId: Long?,
    val note: String,
    val date: LocalDate,
    /** Set when the expense came from a paid bill. */
    val billId: Long?,
    /** The receipt photo's name. */
    val receipt: String? = null,
)

data class ExpenseDraft(
    val amount: Money?,
    val categoryId: Long?,
    val note: String,
    val date: LocalDate,
    val receipt: String? = null,
)

enum class ExpenseError { AmountMissing, CategoryMissing }

/** How much went to one category ([categoryId] null: expenses whose category was deleted). */
data class CategoryShare(val categoryId: Long?, val total: Money)

data class DayExpenses(val date: LocalDate, val total: Money, val expenses: List<Expense>)

data class MonthSummary(
    val month: YearMonth,
    val total: Money,
    /** Biggest first. */
    val byCategory: List<CategoryShare>,
    /** One amount per day of the month: index 0 is the 1st. */
    val byDay: List<Money>,
    /** Days that have expenses, newest first. */
    val days: List<DayExpenses>,
)
