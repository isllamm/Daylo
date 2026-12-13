package app.daylo.feature.expenses.api

import app.daylo.core.common.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

data class ExpenseCategoryInfo(
    val id: Long,
    val builtInKey: String?,
    val name: String,
)

data class CategorySpendInfo(
    val categoryName: String,
    val spent: Money,
    val percent: Int,
)

data class MonthSpendSummary(
    val month: YearMonth,
    val spentTotal: Money,
    val byCategory: List<CategorySpendInfo>,
    val count: Int,
)

/** Expense capability exposed to the Assistant feature. */
interface ExpensesAssistantApi {
    suspend fun listCategories(): List<ExpenseCategoryInfo>
    suspend fun monthSummary(month: YearMonth): MonthSpendSummary
    suspend fun recordExpense(amount: Money, categoryId: Long, note: String, date: LocalDate): Long
}
