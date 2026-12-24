package app.daylo.core.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class HijriCalendarTest {
    @Test
    fun convertsKnownDatesWithinTabularAccuracy() {
        // 2026-12-24 is mid Rajab 1448 AH (Umm al-Qura: 1448-07-15).
        val hijri = HijriDate.fromGregorian(LocalDate(2026, 12, 24))
        assertEquals(1448, hijri.year)
        assertEquals(7, hijri.month)
        assertTrue(hijri.day in 13..17, "Unexpected day: ${hijri.day}")
        assertTrue(hijri.formatEn().contains("Rajab"))
        assertTrue(hijri.formatAr { it.toString() }.contains("رجب"))
    }

    @Test
    fun advancesCleanlyAcrossDays() {
        val a = HijriDate.fromGregorian(LocalDate(2026, 1, 1))
        val b = HijriDate.fromGregorian(LocalDate(2026, 1, 2))
        assertEquals(a.year, b.year)
        assertTrue(b.day == a.day + 1 || (b.month == a.month + 1 && b.day == 1))
    }
}
