package app.daylo.feature.expenses.data.api

import app.daylo.core.common.Money
import app.daylo.feature.expenses.api.ExpenseRecorder
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.expenses.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

class ExpensesTodayProvider(private val repository: ExpenseRepository) : ExpensesToday {
    override fun observeMonthTotal(month: YearMonth): Flow<Money> = repository.observeTotal(month)
}

class RepositoryExpenseRecorder(private val repository: ExpenseRepository) : ExpenseRecorder {
    override suspend fun recordBillPayment(billId: Long, amount: Money, note: String, date: LocalDate): Long =
        repository.addBillPayment(billId, amount, note, date)
}
