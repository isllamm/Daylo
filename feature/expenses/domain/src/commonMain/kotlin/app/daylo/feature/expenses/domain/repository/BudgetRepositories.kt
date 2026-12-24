package app.daylo.feature.expenses.domain.repository

import app.daylo.feature.expenses.domain.model.BudgetSettings
import app.daylo.feature.expenses.domain.model.CapturedTransaction
import app.daylo.feature.expenses.domain.model.ParsedBankNotification
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface BudgetRepository {
    val settings: Flow<BudgetSettings>
    suspend fun saveBudget(monthlyBudgetPiasters: Long?, cycleStartDay: Int)
    suspend fun setAutoCaptureEnabled(enabled: Boolean)
}

interface CapturedTransactionRepository {
    fun observePending(): Flow<List<CapturedTransaction>>
    suspend fun enqueue(parsed: ParsedBankNotification, date: LocalDate): Long
    suspend fun confirm(id: Long): Boolean
    suspend fun dismiss(id: Long)
}

interface NotificationListenerAccess {
    val isSupported: Boolean
    fun isEnabled(): Boolean
    fun openSettings()
}
