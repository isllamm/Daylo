package app.daylo.feature.today.domain.model

import app.daylo.core.common.Money
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.expenses.api.PendingCaptureItem
import app.daylo.feature.expenses.api.SafeToSpendGlance
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.rituals.api.DailyTaskSummary
import app.daylo.feature.water.api.WaterDay

data class TodayDashboard(
    val medicine: MedicineDay,
    val water: WaterDay,
    val monthSpend: Money,
    val billsDue: List<BillDue>,
    val prayer: PrayerDaySummary,
    val safeToSpend: SafeToSpendGlance? = null,
    val pendingCaptures: List<PendingCaptureItem> = emptyList(),
    val tasks: List<DailyTaskSummary> = emptyList(),
    val weeklyFocusMinutes: Int = 0,
)
