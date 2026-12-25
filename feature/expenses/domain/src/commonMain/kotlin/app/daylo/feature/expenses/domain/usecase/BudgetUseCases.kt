package app.daylo.feature.expenses.domain.usecase

import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.common.today
import app.daylo.feature.expenses.domain.model.BudgetSettings
import app.daylo.feature.expenses.domain.model.CapturedTransaction
import app.daylo.feature.expenses.domain.model.SafeToSpendSummary
import app.daylo.feature.expenses.domain.repository.BudgetRepository
import app.daylo.feature.expenses.domain.repository.CapturedTransactionRepository
import app.daylo.feature.expenses.domain.repository.ExpenseRepository
import app.daylo.feature.expenses.domain.rules.BankNotificationParser
import app.daylo.feature.expenses.domain.rules.SafeToSpendCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.yearMonth

class ObserveBudgetSettingsUseCase(private val repository: BudgetRepository) {
    operator fun invoke(): Flow<BudgetSettings> = repository.settings
}

class SaveBudgetSettingsUseCase(private val repository: BudgetRepository) {
    suspend operator fun invoke(monthlyBudget: Money?, cycleStartDay: Int) {
        repository.saveBudget(
            monthlyBudgetPiasters = monthlyBudget?.piasters?.takeIf { it > 0L },
            cycleStartDay = cycleStartDay.coerceIn(SafeToSpendCalculator.MIN_CYCLE_DAY, SafeToSpendCalculator.MAX_CYCLE_DAY),
        )
    }
}

class SetAutoCaptureEnabledUseCase(private val repository: BudgetRepository) {
    suspend operator fun invoke(enabled: Boolean) = repository.setAutoCaptureEnabled(enabled)
}

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveSafeToSpendUseCase(
    private val budgetRepository: BudgetRepository,
    private val expenseRepository: ExpenseRepository,
) {
    operator fun invoke(today: LocalDate, reservedBills: Money = Money.Zero): Flow<SafeToSpendSummary?> =
        budgetRepository.settings.flatMapLatest { settings ->
            val budget = settings.monthlyBudget ?: return@flatMapLatest flowOf(null)
            val (start, end) = SafeToSpendCalculator.cycleBounds(today, settings.cycleStartDay)
            val months = buildSet {
                add(start.yearMonth)
                add(end.yearMonth)
            }.toList()
            val expenseFlows = months.map { expenseRepository.observeMonth(it) }
            combine(expenseFlows) { lists ->
                val all = lists.flatMap { it }
                SafeToSpendCalculator.compute(
                    today = today,
                    monthlyBudget = budget,
                    cycleStartDay = settings.cycleStartDay,
                    expenses = all,
                    reservedBills = reservedBills,
                )
            }
        }
}

class ObservePendingCapturesUseCase(private val repository: CapturedTransactionRepository) {
    operator fun invoke(): Flow<List<CapturedTransaction>> = repository.observePending()
}

class ConfirmCapturedTransactionUseCase(private val repository: CapturedTransactionRepository) {
    suspend operator fun invoke(id: Long): Boolean = repository.confirm(id)
}

class DismissCapturedTransactionUseCase(private val repository: CapturedTransactionRepository) {
    suspend operator fun invoke(id: Long) = repository.dismiss(id)
}

class ParseAndQueueBankMessageUseCase(
    private val repository: CapturedTransactionRepository,
    private val clock: AppClock,
) {
    suspend operator fun invoke(text: String): Boolean {
        val parsed = BankNotificationParser.parsePastedText(text, clock.now().toEpochMilliseconds()) ?: return false
        repository.enqueue(parsed, clock.today())
        return true
    }
}
