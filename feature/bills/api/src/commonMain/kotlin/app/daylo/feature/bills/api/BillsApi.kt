package app.daylo.feature.bills.api

import app.daylo.core.common.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** One unpaid bill. */
data class BillDue(val billId: Long, val name: String, val amount: Money, val dueDate: LocalDate)

/** What Today shows about bills. */
interface BillsToday {
    /** Active bills due on or before [until], soonest first. Overdue ones are included. */
    fun observeDue(until: LocalDate): Flow<List<BillDue>>

    /** Writes the expense and moves the bill to its next date. */
    suspend fun markPaid(billId: Long)
}
