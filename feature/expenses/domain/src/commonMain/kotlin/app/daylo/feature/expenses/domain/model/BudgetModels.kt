package app.daylo.feature.expenses.domain.model

import app.daylo.core.common.Money
import kotlinx.datetime.LocalDate

/** User's payday cycle budget & offline bank notification capture preferences. */
data class BudgetSettings(
    val monthlyBudget: Money? = null,
    val cycleStartDay: Int = 1,
    val autoCaptureEnabled: Boolean = false,
)

/** Computed salary-cycle spending velocity and daily safe allowance. */
data class SafeToSpendSummary(
    val safeToday: Money,
    val cycleSpent: Money,
    val monthlyBudget: Money,
    val reservedBills: Money,
    val dayOfCycle: Int,
    val totalDaysInCycle: Int,
    val daysLeft: Int,
    val cycleStart: LocalDate,
    val cycleEnd: LocalDate,
    val onTrack: Boolean,
    val dailyCumulativePiasters: List<Long>,
)

/** An expense detected offline from an Egyptian bank/wallet notification waiting for confirmation. */
data class CapturedTransaction(
    val id: Long,
    val provider: String,
    val merchant: String,
    val amount: Money,
    val suggestedCategoryKey: String,
    val date: LocalDate,
    val capturedAtMillis: Long,
)

/** Result of parsing a single bank or mobile wallet notification string offline. */
data class ParsedBankNotification(
    val provider: String,
    val merchant: String,
    val amount: Money,
    val suggestedCategoryKey: String,
    val dedupeKey: String,
)
