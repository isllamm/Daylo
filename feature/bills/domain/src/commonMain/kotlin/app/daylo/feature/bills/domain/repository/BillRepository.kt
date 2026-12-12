package app.daylo.feature.bills.domain.repository

import app.daylo.feature.bills.domain.model.Bill
import app.daylo.feature.bills.domain.model.BillDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface BillRepository {
    /** Active bills first, each group by next due date. */
    fun observeAll(): Flow<List<Bill>>

    suspend fun bill(id: Long): Bill?

    suspend fun active(): List<Bill>

    /** Adds ([id] null) or updates a bill. Returns its id. */
    suspend fun save(id: Long?, draft: BillDraft): Long

    suspend fun delete(id: Long)

    /**
     * In one transaction: writes the expense (dated [paidOn]) and moves the bill to its next due date.
     * Returns the paid bill as it was, or null when it no longer exists.
     */
    suspend fun markPaid(id: Long, paidOn: LocalDate): Bill?
}
