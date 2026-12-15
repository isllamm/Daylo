package app.daylo.feature.prayer.domain

import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AsrMethod
import app.daylo.feature.prayer.domain.model.CalculationMethod
import app.daylo.feature.prayer.domain.model.PrayerSettings
import app.daylo.feature.prayer.domain.rules.EgyptAndArabCities
import app.daylo.feature.prayer.domain.rules.PrayerTimeCalculator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

class PrayerTimeCalculatorTest {
    private val cairoZone = TimeZone.of("Africa/Cairo")

    @Test
    fun calculatesAccurateCairoWinterTimes() {
        val date = LocalDate(2026, 12, 15)
        val result = PrayerTimeCalculator.calculate(
            date = date,
            latitude = EgyptAndArabCities.CAIRO_LAT,
            longitude = EgyptAndArabCities.CAIRO_LON,
            zone = cairoZone,
            method = CalculationMethod.Egyptian,
            asrMethod = AsrMethod.Standard,
        )
        val times = result.times
        assertInRange(times.getValue(PrayerName.Fajr), LocalTime(5, 8), LocalTime(5, 18))
        assertInRange(times.getValue(PrayerName.Sunrise), LocalTime(6, 38), LocalTime(6, 48))
        assertInRange(times.getValue(PrayerName.Dhuhr), LocalTime(11, 47), LocalTime(11, 56))
        assertInRange(times.getValue(PrayerName.Asr), LocalTime(14, 33), LocalTime(14, 43))
        assertInRange(times.getValue(PrayerName.Maghrib), LocalTime(16, 53), LocalTime(17, 3))
        assertInRange(times.getValue(PrayerName.Isha), LocalTime(18, 14), LocalTime(18, 25))

        val ordered = PrayerName.entries.map { times.getValue(it) }
        assertEquals(ordered.sorted(), ordered)
    }

    @Test
    fun respectsCairoSummerDstAutomatically() {
        val date = LocalDate(2026, 6, 21)
        val result = PrayerTimeCalculator.calculate(
            date = date,
            latitude = EgyptAndArabCities.CAIRO_LAT,
            longitude = EgyptAndArabCities.CAIRO_LON,
            zone = cairoZone,
            method = CalculationMethod.Egyptian,
            asrMethod = AsrMethod.Standard,
        )
        val times = result.times
        assertInRange(times.getValue(PrayerName.Fajr), LocalTime(4, 2), LocalTime(4, 15))
        assertInRange(times.getValue(PrayerName.Dhuhr), LocalTime(12, 52), LocalTime(13, 1))
        assertInRange(times.getValue(PrayerName.Maghrib), LocalTime(19, 55), LocalTime(20, 5))
        assertInRange(times.getValue(PrayerName.Isha), LocalTime(21, 28), LocalTime(21, 40))
    }

    @Test
    fun hanafiAsrIsLaterThanStandardAndUmmAlQuraUsesNinetyMinutesForIsha() {
        val date = LocalDate(2026, 12, 15)
        val standard = PrayerTimeCalculator.calculate(
            date,
            EgyptAndArabCities.CAIRO_LAT,
            EgyptAndArabCities.CAIRO_LON,
            cairoZone,
            CalculationMethod.Egyptian,
            AsrMethod.Standard,
        )
        val hanafi = PrayerTimeCalculator.calculate(
            date,
            EgyptAndArabCities.CAIRO_LAT,
            EgyptAndArabCities.CAIRO_LON,
            cairoZone,
            CalculationMethod.Egyptian,
            AsrMethod.Hanafi,
        )
        val stdMin = standard.times.getValue(PrayerName.Asr).toMinutes()
        val hanMin = hanafi.times.getValue(PrayerName.Asr).toMinutes()
        assertTrue(hanMin - stdMin in 30..75, "Expected Hanafi Asr 30-75 min later, was ${hanMin - stdMin}")

        val umm = PrayerTimeCalculator.calculate(
            date,
            21.4225,
            39.8262,
            TimeZone.of("Asia/Riyadh"),
            CalculationMethod.UmmAlQura,
            AsrMethod.Standard,
        )
        val maghribMin = umm.times.getValue(PrayerName.Maghrib).toMinutes()
        val ishaMin = umm.times.getValue(PrayerName.Isha).toMinutes()
        assertEquals(90, ishaMin - maghribMin)
    }

    @Test
    fun offsetsAndNextPrayerRolloverWork() {
        val date = LocalDate(2026, 12, 15)
        val base = PrayerTimeCalculator.calculate(date, cairoZone, PrayerSettings())
        val shifted = PrayerTimeCalculator.calculate(
            date,
            cairoZone,
            PrayerSettings(minuteOffsets = mapOf(PrayerName.Maghrib to 4, PrayerName.Fajr to -2)),
        )
        assertEquals(base.times.getValue(PrayerName.Maghrib).toMinutes() + 4, shifted.times.getValue(PrayerName.Maghrib).toMinutes())
        assertEquals(base.times.getValue(PrayerName.Fajr).toMinutes() - 2, shifted.times.getValue(PrayerName.Fajr).toMinutes())
        assertEquals(base.times.getValue(PrayerName.Dhuhr), shifted.times.getValue(PrayerName.Dhuhr))

        val settings = PrayerSettings()
        val earlyMorning = LocalDateTime(date, LocalTime(3, 0)).toInstant(cairoZone)
        val firstNext = PrayerTimeCalculator.nextPrayer(earlyMorning, cairoZone, settings)
        assertEquals(PrayerName.Fajr, firstNext.prayer)
        assertEquals(date, firstNext.date)

        val afternoon = LocalDateTime(date, LocalTime(13, 0)).toInstant(cairoZone)
        val asrNext = PrayerTimeCalculator.nextPrayer(afternoon, cairoZone, settings)
        assertEquals(PrayerName.Asr, asrNext.prayer)

        val lateNight = LocalDateTime(date, LocalTime(22, 0)).toInstant(cairoZone)
        val tomorrowNext = PrayerTimeCalculator.nextPrayer(lateNight, cairoZone, settings)
        assertEquals(PrayerName.Fajr, tomorrowNext.prayer)
        assertEquals(LocalDate(2026, 12, 16), tomorrowNext.date)
    }

    private fun assertInRange(actual: LocalTime, start: LocalTime, end: LocalTime) {
        assertTrue(actual in start..end, "Expected $actual in $start..$end")
    }

    private fun LocalTime.toMinutes(): Int = hour * 60 + minute
}
