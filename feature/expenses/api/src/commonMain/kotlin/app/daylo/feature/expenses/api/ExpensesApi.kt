package app.daylo.feature.expenses.api

import app.daylo.core.common.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/** What Today shows about spending. */
interface ExpensesToday {
    /** Everything spent in [month]. */
    fun observeMonthTotal(month: YearMonth): Flow<Money>
}

/** Lets Bills write an expense when a bill is marked paid. */
interface ExpenseRecorder {
    /** Saves [amount] on [date] in the built-in "Bills" category, linked to the bill. Returns the expense id. */
    suspend fun recordBillPayment(billId: Long, amount: Money, note: String, date: LocalDate): Long
}
