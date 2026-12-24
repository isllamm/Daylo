package app.daylo.feature.expenses.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import app.daylo.core.common.Money
import app.daylo.feature.expenses.domain.model.BudgetSettings
import app.daylo.feature.expenses.domain.repository.BudgetRepository
import app.daylo.feature.expenses.domain.rules.SafeToSpendCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import okio.IOException

class DataStoreBudgetRepository(
    private val dataStore: DataStore<Preferences>,
) : BudgetRepository {

    override val settings: Flow<BudgetSettings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            val budget = prefs[MONTHLY_BUDGET_PIASTERS]?.takeIf { it > 0L }?.let(::Money)
            val cycleDay = (prefs[CYCLE_START_DAY] ?: 1)
                .coerceIn(SafeToSpendCalculator.MIN_CYCLE_DAY, SafeToSpendCalculator.MAX_CYCLE_DAY)
            BudgetSettings(
                monthlyBudget = budget,
                cycleStartDay = cycleDay,
                autoCaptureEnabled = prefs[DEVICE_AUTO_CAPTURE] ?: false,
            )
        }
        .distinctUntilChanged()

    override suspend fun saveBudget(monthlyBudgetPiasters: Long?, cycleStartDay: Int) {
        dataStore.edit { prefs ->
            if (monthlyBudgetPiasters != null && monthlyBudgetPiasters > 0L) {
                prefs[MONTHLY_BUDGET_PIASTERS] = monthlyBudgetPiasters
            } else {
                prefs.remove(MONTHLY_BUDGET_PIASTERS)
            }
            prefs[CYCLE_START_DAY] = cycleStartDay.coerceIn(
                SafeToSpendCalculator.MIN_CYCLE_DAY,
                SafeToSpendCalculator.MAX_CYCLE_DAY,
            )
        }
    }

    override suspend fun setAutoCaptureEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[DEVICE_AUTO_CAPTURE] = enabled }
    }

    private companion object {
        val MONTHLY_BUDGET_PIASTERS = longPreferencesKey("budget_monthly_piasters")
        val CYCLE_START_DAY = intPreferencesKey("budget_cycle_start_day")
        // Device-specific preference (excluded from cross-phone backup restore).
        val DEVICE_AUTO_CAPTURE = booleanPreferencesKey("device_auto_capture_enabled")
    }
}
