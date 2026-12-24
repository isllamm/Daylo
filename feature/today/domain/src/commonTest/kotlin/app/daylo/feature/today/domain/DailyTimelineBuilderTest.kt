package app.daylo.feature.today.domain

import app.daylo.core.common.Money
import app.daylo.core.common.settings.HomeModule
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.medicine.api.PlannedDose
import app.daylo.feature.prayer.api.NextPrayerInfo
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.api.PrayerTimeSlot
import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.rituals.api.DailyTaskSummary
import app.daylo.feature.today.domain.rules.DailyTimelineBuilder
import app.daylo.feature.today.domain.rules.TimelineEntry
import app.daylo.feature.water.api.WaterDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class DailyTimelineBuilderTest {
    private val date = LocalDate(2026, 12, 24)
    private val prayer = PrayerDaySummary(
        date = date,
        cityId = "cairo",
        cityNameEn = "Cairo",
        cityNameAr = "القاهرة",
        slots = listOf(
            PrayerTimeSlot(PrayerName.Fajr, LocalTime(5, 8), prayed = true),
            PrayerTimeSlot(PrayerName.Sunrise, LocalTime(6, 40), prayed = false),
            PrayerTimeSlot(PrayerName.Dhuhr, LocalTime(12, 4), prayed = false),
            PrayerTimeSlot(PrayerName.Asr, LocalTime(15, 10), prayed = false),
            PrayerTimeSlot(PrayerName.Maghrib, LocalTime(17, 31), prayed = false),
            PrayerTimeSlot(PrayerName.Isha, LocalTime(18, 54), prayed = false),
        ),
        next = NextPrayerInfo(PrayerName.Dhuhr, date, LocalTime(12, 4)),
        prayedCount = 1,
        obligatoryCount = 5,
    )

    @Test
    fun ordersPrayersDosesBillsAndReadingChronologically() {
        val med = MedicineDay(
            date = date,
            hasMedicines = true,
            doses = listOf(PlannedDose(1, "Vitamin D", "1 cap", LocalTime(13, 0), DoseStatus.Open)),
            refills = emptyList(),
        )
        val bills = listOf(BillDue(10, "Internet", Money.pounds(420), date))
        val book = BookNow(5, "Atomic Habits", "James Clear", currentPage = 140, totalPages = 320)

        val tasks = listOf(DailyTaskSummary(9, "Call doctor", date, anchorPrayer = "Asr", done = false))
        val entries = DailyTimelineBuilder.build(prayer, med, bills, book, emptySet(), tasks)
        assertEquals(9, entries.size)
        assertTrue(entries[0] is TimelineEntry.PrayerSlot) // Fajr 05:08
        assertTrue(entries[1] is TimelineEntry.PrayerSlot) // Dhuhr 12:04
        assertTrue(entries[2] is TimelineEntry.DoseSlot)   // Vitamin D 13:00
        assertTrue(entries[3] is TimelineEntry.PrayerSlot) // Asr 15:10
        assertTrue(entries[4] is TimelineEntry.TaskSlot)   // Call doctor 15:25
        assertTrue(entries[8] is TimelineEntry.ReadingSlot) // Reading 21:30
    }

    @Test
    fun hidesOptedOutModulesAndComputesEquilibrium() {
        val med = MedicineDay(
            date = date,
            hasMedicines = true,
            doses = listOf(PlannedDose(1, "Vitamin D", "1 cap", LocalTime(13, 0), DoseStatus.Taken)),
            refills = emptyList(),
        )
        val water = WaterDay(date, totalMl = 2_000, goalMl = 2_500)
        val entries = DailyTimelineBuilder.build(prayer, med, emptyList(), null, setOf(HomeModule.Medicine))
        assertTrue(entries.none { it is TimelineEntry.DoseSlot })

        val eq = DailyTimelineBuilder.equilibrium(prayer, med, water, emptySet())
        // 5 prayers (1 done) + 1 dose (1 done) + 1 water (>=75% -> 1 done) = 3 / 7 = 42%
        assertEquals(3, eq.completed)
        assertEquals(7, eq.total)
        assertEquals(42, eq.percent)
    }
}
