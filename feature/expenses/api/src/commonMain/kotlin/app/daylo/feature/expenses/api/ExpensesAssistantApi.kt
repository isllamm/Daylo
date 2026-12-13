package app.daylo.feature.expenses.api

import app.daylo.core.common.Money
import kotlinx.datetime.LocalDate

data class ExpenseCategoryInfo(
    val id: Long,
    val builtInKey: String?,
    val name: String,
)

/** Expense capability exposed to the Assistant feature. */
interface ExpensesAssistantApi {
    suspend fun listCategories(): List<ExpenseCategoryInfo>
    suspend fun recordExpense(amount: Money, categoryId: Long, note: String, date: LocalDate): Long
}
