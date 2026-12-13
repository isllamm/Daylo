package app.daylo.feature.bills.api

/** Bills capability exposed to the Assistant feature. */
interface BillsAssistantApi {
    suspend fun listActiveBills(): List<BillDue>
    suspend fun markPaid(billId: Long)
}
