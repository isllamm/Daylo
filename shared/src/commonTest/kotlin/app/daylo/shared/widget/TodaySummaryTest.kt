package app.daylo.shared.widget

import app.daylo.core.common.Money
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.medicine.api.PlannedDose
import app.daylo.feature.prayer.api.NextPrayerInfo
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.water.api.WaterDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class TodaySummaryTest {
    private val today = LocalDate(2026, 12, 10)
    private val water = WaterDay(today, totalMl = 1_250, goalMl = 2_500)

    private fun dose(name: String, hour: Int, status: DoseStatus) = PlannedDose(1, name, "1 pill", LocalTime(hour, 0), status)

    @Test
    fun theNextDoseIsTheEarliestOneStillOpen() {
        val medicine = MedicineDay(
            today,
            hasMedicines = true,
            doses = listOf(dose("Omega-3", 21, DoseStatus.Open), dose("Vitamin D", 8, DoseStatus.Taken), dose("Iron", 14, DoseStatus.Open)),
            refills = emptyList(),
        )
        val prayerSummary = PrayerDaySummary(
            date = today,
            cityId = "cairo",
            cityNameEn = "Cairo",
            cityNameAr = "القاهرة",
            slots = emptyList(),
            next = NextPrayerInfo(PrayerName.Asr, today, LocalTime(14, 38)),
            prayedCount = 2,
            obligatoryCount = 5,
        )
        val summary = TodaySummary.of(today, locked = false, medicine, water, bills = emptyList(), prayer = prayerSummary, safeToday = Money.pounds(350))
        assertEquals(NextDose("Iron", LocalTime(14, 0)), summary.nextDose)
        assertEquals(1_250, summary.waterMl)
        assertEquals(PrayerName.Asr, summary.nextPrayer?.prayer)
        assertEquals(Money.pounds(350), summary.safeToday)
    }

    @Test
    fun allDoneMeansNoNextDose() {
        val medicine = MedicineDay(today, hasMedicines = true, doses = listOf(dose("Iron", 8, DoseStatus.Skipped)), refills = emptyList())
        assertNull(TodaySummary.of(today, locked = false, medicine, water, bills = emptyList()).nextDose)
    }

    @Test
    fun billsCountOnlyThisWeekAndOverdue() {
        val medicine = MedicineDay(today, hasMedicines = false, doses = emptyList(), refills = emptyList())
        val bills = listOf(
            BillDue(1, "Rent", Money(500_000), today.minusDays(2)),
            BillDue(2, "Internet", Money(50_000), LocalDate(2026, 12, 17)),
            BillDue(3, "Gym", Money(80_000), LocalDate(2026, 12, 18)),
        )
        assertEquals(2, TodaySummary.of(today, locked = false, medicine, water, bills).billsDue)
    }

    private fun LocalDate.minusDays(days: Int) = LocalDate.fromEpochDays(toEpochDays() - days)
}
