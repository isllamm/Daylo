package app.daylo.feature.bills.api

import app.daylo.core.common.Money

/** Bills capability exposed to the Assistant feature. */
interface BillsAssistantApi {
    suspend fun listActiveBills(): List<BillDue>
    suspend fun estimatedMonthlyTotal(): Money
    suspend fun markPaid(billId: Long)
}
