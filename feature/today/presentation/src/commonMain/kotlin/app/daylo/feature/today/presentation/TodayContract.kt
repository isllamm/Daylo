package app.daylo.feature.today.presentation

import app.daylo.core.common.Money
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.today.domain.rules.Greeting
import app.daylo.feature.water.api.WaterDay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

data class TodayState(
    val greeting: Greeting = Greeting.Morning,
    val date: LocalDate? = null,
    val medicine: MedicineDay? = null,
    val water: WaterDay? = null,
    val prayer: PrayerDaySummary? = null,
    val notificationsOff: Boolean = false,
    /** Everything spent this month. Null until it loads. */
    val monthSpend: Money? = null,
    /** Unpaid bills due within [BILLS_AHEAD_DAYS] days, overdue ones first. */
    val billsDue: List<BillDue> = emptyList(),
    /** Bills whose Mark paid tap is being saved. */
    val payingBills: Set<Long> = emptySet(),
    /** The book you are reading; null when none. */
    val readingNow: BookNow? = null,
    /** "+10 pages" is being saved. */
    val readingBusy: Boolean = false,
) {
    companion object {
        /** Today lists bills due this many days ahead (and any overdue). */
        const val BILLS_AHEAD_DAYS = 7

        /** At most this many bills show on Today; the rest are a tap away. */
        const val BILLS_SHOWN = 3
    }
}

sealed interface TodayIntent {
    /** Read the clock again (on start and when the screen comes back). */
    data object Refresh : TodayIntent
    data object OpenAssistant : TodayIntent
    data object OpenSettings : TodayIntent
    data object OpenPrayer : TodayIntent
    data object OpenMedicine : TodayIntent
    data object AddMedicine : TodayIntent
    data class TakeDose(val medicineId: Long, val time: LocalTime) : TodayIntent
    data object OpenWater : TodayIntent
    data class AddWater(val amountMl: Int) : TodayIntent
    data object TurnOnNotifications : TodayIntent
    data object OpenExpenses : TodayIntent
    data object OpenBills : TodayIntent
    data class PayBill(val billId: Long) : TodayIntent
    data object OpenReading : TodayIntent
    data class ReadPages(val bookId: Long) : TodayIntent
}

sealed interface TodayEffect {
    data object OpenAssistant : TodayEffect
    data object OpenSettings : TodayEffect
    data object OpenPrayer : TodayEffect
    data object OpenMedicine : TodayEffect
    data object AddMedicine : TodayEffect
    data object OpenWater : TodayEffect
    data class DoseTaken(val name: String) : TodayEffect
    data class WaterAdded(val amountMl: Int) : TodayEffect
    data object OpenExpenses : TodayEffect
    data object OpenBills : TodayEffect
    data object BillPaid : TodayEffect
    data object OpenReading : TodayEffect
}
