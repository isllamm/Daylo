package app.daylo.feature.expenses.data.api

import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.common.today
import app.daylo.feature.expenses.api.CategorySpendInfo
import app.daylo.feature.expenses.api.ExpenseCategoryInfo
import app.daylo.feature.expenses.api.ExpenseRecorder
import app.daylo.feature.expenses.api.ExpensesAssistantApi
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.expenses.api.MonthSpendSummary
import app.daylo.feature.expenses.api.PendingCaptureItem
import app.daylo.feature.expenses.api.SafeToSpendGlance
import app.daylo.feature.expenses.domain.repository.BudgetRepository
import app.daylo.feature.expenses.domain.repository.CapturedTransactionRepository
import app.daylo.feature.expenses.domain.repository.ExpenseRepository
import app.daylo.feature.expenses.domain.rules.BankNotificationParser
import app.daylo.feature.expenses.domain.rules.BuiltInCategories
import app.daylo.feature.expenses.domain.rules.MonthMath
import app.daylo.feature.expenses.domain.usecase.ObserveSafeToSpendUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

class ExpensesTodayProvider(
    private val repository: ExpenseRepository,
    private val budgetRepository: BudgetRepository,
    private val capturedRepository: CapturedTransactionRepository,
    private val clock: AppClock,
) : ExpensesToday {
    private val safeToSpend = ObserveSafeToSpendUseCase(budgetRepository, repository)

    override fun observeMonthTotal(month: YearMonth): Flow<Money> = repository.observeTotal(month)

    override fun observeSafeToSpend(date: LocalDate, reservedBills: Money): Flow<SafeToSpendGlance?> =
        safeToSpend(date, reservedBills).map { summary ->
            summary?.let {
                SafeToSpendGlance(
                    safeToday = it.safeToday,
                    monthlyBudget = it.monthlyBudget,
                    cycleSpent = it.cycleSpent,
                    dayOfCycle = it.dayOfCycle,
                    totalDaysInCycle = it.totalDaysInCycle,
                    cycleStartDay = it.cycleStart.day,
                    onTrack = it.onTrack,
                )
            }
        }

    override fun observePendingCaptures(): Flow<List<PendingCaptureItem>> =
        capturedRepository.observePending().map { list ->
            list.map {
                PendingCaptureItem(
                    id = it.id,
                    provider = it.provider,
                    merchant = it.merchant,
                    amount = it.amount,
                    suggestedCategoryKey = it.suggestedCategoryKey,
                )
            }
        }

    override suspend fun confirmCapture(id: Long): Boolean = capturedRepository.confirm(id)

    override suspend fun dismissCapture(id: Long) = capturedRepository.dismiss(id)

    override suspend fun addQuickExpense(amount: Money, note: String, date: LocalDate): Long {
        val categories = repository.observeCategories().first()
        val categoryId = categories.firstOrNull { it.key == BuiltInCategories.FOOD }?.id
            ?: categories.firstOrNull()?.id
            ?: return 0L
        return repository.save(id = null, amount = amount, categoryId = categoryId, note = note.trim(), date = date, receipt = null)
    }

    override suspend fun captureSharedBankText(subject: String, text: String): Boolean {
        val parsed = BankNotificationParser.parse("", subject, text, clock.now().toEpochMilliseconds()) ?: return false
        capturedRepository.enqueue(parsed, clock.today())
        return true
    }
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
