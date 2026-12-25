package app.daylo.feature.expenses.api

import app.daylo.core.common.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/** Summary of the user's payday-cycle Safe-to-Spend allowance for Today / Home widgets. */
data class SafeToSpendGlance(
    val safeToday: Money,
    val monthlyBudget: Money,
    val cycleSpent: Money,
    val dayOfCycle: Int,
    val totalDaysInCycle: Int,
    val cycleStartDay: Int,
    val onTrack: Boolean,
)

/** One offline-captured bank/wallet notification waiting for 1-tap review on Now. */
data class PendingCaptureItem(
    val id: Long,
    val provider: String,
    val merchant: String,
    val amount: Money,
    val suggestedCategoryKey: String,
)

/** What Today shows about spending and offline-captured bank alerts. */
interface ExpensesToday {
    /** Everything spent in [month]. */
    fun observeMonthTotal(month: YearMonth): Flow<Money>

    /** Payday-cycle safe-to-spend summary; emits null when no monthly budget is configured. */
    fun observeSafeToSpend(date: LocalDate, reservedBills: Money = Money.Zero): Flow<SafeToSpendGlance?> = flowOf(null)

    /** Pending offline-captured bank/wallet transactions awaiting confirmation. */
    fun observePendingCaptures(): Flow<List<PendingCaptureItem>> = flowOf(emptyList())

    suspend fun confirmCapture(id: Long): Boolean = false

    suspend fun dismissCapture(id: Long) = Unit

    /** Adds a quick expense (used by Smart Quick-Capture presets and offline parsing). */
    suspend fun addQuickExpense(amount: Money, note: String, date: LocalDate): Long = 0L

    /** Parses a shared Egyptian bank / wallet / InstaPay alert and queues it for 1-tap review. */
    suspend fun captureSharedBankText(subject: String, text: String): Boolean = false
}

/** Lets Bills write an expense when a bill is marked paid. */
interface ExpenseRecorder {
    /** Saves [amount] on [date] in the built-in "Bills" category, linked to the bill. Returns the expense id. */
    suspend fun recordBillPayment(billId: Long, amount: Money, note: String, date: LocalDate): Long
}
