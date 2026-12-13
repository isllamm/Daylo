package app.daylo.feature.expenses.data.api

import app.daylo.core.common.Money
import app.daylo.feature.expenses.api.CategorySpendInfo
import app.daylo.feature.expenses.api.ExpenseCategoryInfo
import app.daylo.feature.expenses.api.ExpenseRecorder
import app.daylo.feature.expenses.api.ExpensesAssistantApi
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.expenses.api.MonthSpendSummary
import app.daylo.feature.expenses.domain.repository.ExpenseRepository
import app.daylo.feature.expenses.domain.rules.MonthMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

class ExpensesTodayProvider(private val repository: ExpenseRepository) : ExpensesToday {
    override fun observeMonthTotal(month: YearMonth): Flow<Money> = repository.observeTotal(month)
}

class RepositoryExpenseRecorder(private val repository: ExpenseRepository) : ExpenseRecorder {
    override suspend fun recordBillPayment(billId: Long, amount: Money, note: String, date: LocalDate): Long =
        repository.addBillPayment(billId, amount, note, date)
}

class ExpensesAssistantApiImpl(private val repository: ExpenseRepository) : ExpensesAssistantApi {
    override suspend fun listCategories(): List<ExpenseCategoryInfo> =
        repository.observeCategories().first().map { category ->
            ExpenseCategoryInfo(
                id = category.id,
                builtInKey = category.key,
                name = category.name.ifBlank { category.key.orEmpty() },
            )
        }

    override suspend fun monthSummary(month: YearMonth): MonthSpendSummary {
        val categories = repository.observeCategories().first().associateBy { it.id }
        val expenses = repository.observeMonth(month).first()
        val summary = MonthMath.summarize(month, expenses)
        val breakdown = summary.byCategory.map { share ->
            val cat = share.categoryId?.let { categories[it] }
            val name = cat?.let { it.name.ifBlank { it.key.orEmpty() } }.orEmpty().ifBlank { "Uncategorized" }
            CategorySpendInfo(
                categoryName = name,
                spent = share.total,
                percent = MonthMath.percent(share.total, summary.total),
            )
        }
        return MonthSpendSummary(
            month = month,
            spentTotal = summary.total,
            byCategory = breakdown,
            count = expenses.size,
        )
    }

    override suspend fun recordExpense(amount: Money, categoryId: Long, note: String, date: LocalDate): Long =
        repository.save(id = null, amount = amount, categoryId = categoryId, note = note.trim(), date = date, receipt = null)
}
