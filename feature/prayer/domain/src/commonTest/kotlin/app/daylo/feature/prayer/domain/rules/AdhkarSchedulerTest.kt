package app.daylo.feature.prayer.domain.rules

import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.api.PrayerTimeSlot
import app.daylo.feature.prayer.domain.model.AdhkarCollection
import app.daylo.feature.prayer.domain.model.AdhkarDayProgress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class AdhkarSchedulerTest {
    private val date = LocalDate(2026, 12, 26)

    private fun summary(prayed: Set<PrayerName> = emptySet()) = PrayerDaySummary(
        date = date,
        cityId = "cairo",
        cityNameEn = "Cairo",
        cityNameAr = "القاهرة",
        slots = listOf(
            PrayerTimeSlot(PrayerName.Fajr, LocalTime(5, 15), PrayerName.Fajr in prayed),
            PrayerTimeSlot(PrayerName.Sunrise, LocalTime(6, 48), false),
            PrayerTimeSlot(PrayerName.Dhuhr, LocalTime(11, 56), PrayerName.Dhuhr in prayed),
            PrayerTimeSlot(PrayerName.Asr, LocalTime(14, 42), PrayerName.Asr in prayed),
            PrayerTimeSlot(PrayerName.Maghrib, LocalTime(17, 2), PrayerName.Maghrib in prayed),
            PrayerTimeSlot(PrayerName.Isha, LocalTime(18, 25), PrayerName.Isha in prayed),
        ),
        next = null,
        prayedCount = prayed.count { it.isObligatory },
        obligatoryCount = 5,
    )

    @Test
    fun hidesCompletedDailyCollections() {
        val result = AdhkarScheduler.evaluate(
            summary = summary(),
            nowTime = LocalTime(9, 0),
            progress = AdhkarDayProgress(
                date = date,
                morningDone = true,
                eveningDone = false,
                sleepDone = true,
                completedPostPrayers = setOf(PrayerName.Fajr),
            ),
        )
        assertEquals(listOf(AdhkarCollection.Evening), result.visibleCollections)
        assertNull(result.pendingPostPrayer)
        assertEquals(AdhkarCollection.Evening, result.recommended)
    }

    @Test
    fun postPrayerAppearsAfterEachPrayerAndHidesOnceCompletedForThatPrayer() {
        // After Fajr arrives, PostPrayer is pending for Fajr.
        val afterFajr = AdhkarScheduler.evaluate(
            summary = summary(),
            nowTime = LocalTime(5, 30),
            progress = AdhkarDayProgress(date),
        )
        assertEquals(PrayerName.Fajr, afterFajr.pendingPostPrayer)
        assertEquals(AdhkarCollection.PostPrayer, afterFajr.visibleCollections.first())
        assertEquals(AdhkarCollection.PostPrayer, afterFajr.recommended)

        // Completing PostPrayer for Fajr hides PostPrayer until Dhuhr.
        val afterFajrDone = AdhkarScheduler.evaluate(
            summary = summary(prayed = setOf(PrayerName.Fajr)),
            nowTime = LocalTime(8, 0),
            progress = AdhkarDayProgress(date, completedPostPrayers = setOf(PrayerName.Fajr)),
        )
        assertNull(afterFajrDone.pendingPostPrayer)
        assertTrue(AdhkarCollection.PostPrayer !in afterFajrDone.visibleCollections)
        assertEquals(AdhkarCollection.Morning, afterFajrDone.recommended)

        // Once Dhuhr arrives, PostPrayer automatically reappears for Dhuhr!
        val afterDhuhr = AdhkarScheduler.evaluate(
            summary = summary(prayed = setOf(PrayerName.Fajr)),
            nowTime = LocalTime(12, 10),
            progress = AdhkarDayProgress(date, completedPostPrayers = setOf(PrayerName.Fajr)),
        )
        assertEquals(PrayerName.Dhuhr, afterDhuhr.pendingPostPrayer)
        assertEquals(AdhkarCollection.PostPrayer, afterDhuhr.visibleCollections.first())
        assertEquals(AdhkarCollection.PostPrayer, afterDhuhr.recommended)
    }

    @Test
    fun returnsEmptyWhenAllDueCollectionsAreCompleted() {
        val result = AdhkarScheduler.evaluate(
            summary = summary(prayed = setOf(PrayerName.Fajr, PrayerName.Dhuhr)),
            nowTime = LocalTime(13, 0),
            progress = AdhkarDayProgress(
                date = date,
                morningDone = true,
                eveningDone = true,
                sleepDone = true,
                completedPostPrayers = setOf(PrayerName.Fajr, PrayerName.Dhuhr),
            ),
        )
        assertTrue(result.visibleCollections.isEmpty())
        assertNull(result.pendingPostPrayer)
        assertNull(result.recommended)
    }
}
