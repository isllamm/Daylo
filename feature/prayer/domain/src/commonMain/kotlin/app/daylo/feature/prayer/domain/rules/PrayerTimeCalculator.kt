package app.daylo.feature.prayer.domain.rules

import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerTimeSlot
import app.daylo.feature.prayer.api.NextPrayerInfo
import app.daylo.feature.prayer.domain.model.AsrMethod
import app.daylo.feature.prayer.domain.model.CalculatedDayPrayers
import app.daylo.feature.prayer.domain.model.CalculationMethod
import app.daylo.feature.prayer.domain.model.PrayerSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.offsetAt
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * Pure-Kotlin offline astronomical prayer times calculator (two-pass solar position).
 * Respects DST automatically by resolving the time zone's UTC offset for each target date.
 */
object PrayerTimeCalculator {
    private const val SUNRISE_SUNSET_ANGLE_DEG = 0.833

    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zone: TimeZone,
        method: CalculationMethod,
        asrMethod: AsrMethod,
        offsets: Map<PrayerName, Int> = emptyMap(),
    ): CalculatedDayPrayers {
        val noonInstant = LocalDateTime(date, LocalTime(12, 0)).toInstant(zone)
        val utcOffsetHours = zone.offsetAt(noonInstant).totalSeconds / 3600.0
        val jd = julianDate(date.year, date.month.number, date.day) - longitude / (15.0 * 24.0)

        var fajr = 5.0
        var sunrise = 6.0
        var dhuhr = 12.0
        var asr = 15.0
        var maghrib = 18.0
        var isha = 19.0

        repeat(2) {
            fajr = sunAngleTime(jd, fajr / 24.0, latitude, method.fajrAngle, ccw = true)
            sunrise = sunAngleTime(jd, sunrise / 24.0, latitude, SUNRISE_SUNSET_ANGLE_DEG, ccw = true)
            dhuhr = midDay(jd + dhuhr / 24.0)
            asr = asrTime(jd, asr / 24.0, latitude, asrMethod.shadowFactor)
            maghrib = sunAngleTime(jd, maghrib / 24.0, latitude, SUNRISE_SUNSET_ANGLE_DEG, ccw = false)
            val interval = method.ishaIntervalMinutes
            isha = if (interval != null) {
                maghrib + interval / 60.0
            } else {
                sunAngleTime(jd, isha / 24.0, latitude, method.ishaAngle ?: 17.5, ccw = false)
            }
        }

        val zoneShiftHours = utcOffsetHours - longitude / 15.0
        val rawHours = mapOf(
            PrayerName.Fajr to fajr + zoneShiftHours,
            PrayerName.Sunrise to sunrise + zoneShiftHours,
            PrayerName.Dhuhr to dhuhr + zoneShiftHours,
            PrayerName.Asr to asr + zoneShiftHours,
            PrayerName.Maghrib to maghrib + zoneShiftHours,
            PrayerName.Isha to isha + zoneShiftHours,
        )

        val times = rawHours.mapValues { (prayer, hours) ->
            val minutes = (hours * 60.0).roundToInt() + (offsets[prayer] ?: 0)
            val clamped = minutes.coerceIn(0, 23 * 60 + 59)
            LocalTime(clamped / 60, clamped % 60)
        }
        return CalculatedDayPrayers(date = date, times = times)
    }

    fun calculate(date: LocalDate, zone: TimeZone, settings: PrayerSettings): CalculatedDayPrayers =
        calculate(
            date = date,
            latitude = settings.latitude,
            longitude = settings.longitude,
            zone = zone,
            method = settings.method,
            asrMethod = settings.asrMethod,
            offsets = settings.minuteOffsets,
        )

    fun nextPrayer(
        now: Instant,
        zone: TimeZone,
        settings: PrayerSettings,
        includeSunrise: Boolean = false,
    ): NextPrayerInfo {
        val localNow = now.toLocalDateTime(zone)
        val today = localNow.date
        val todayTimes = calculate(today, zone, settings).times
        val candidates = PrayerName.entries.filter { includeSunrise || it.isObligatory }
        for (prayer in candidates) {
            val time = todayTimes.getValue(prayer)
            if (time > localNow.time) {
                return NextPrayerInfo(prayer = prayer, date = today, time = time)
            }
        }
        val tomorrow = today.plus(1, DateTimeUnit.DAY)
        val tomorrowFajr = calculate(tomorrow, zone, settings).times.getValue(PrayerName.Fajr)
        return NextPrayerInfo(prayer = PrayerName.Fajr, date = tomorrow, time = tomorrowFajr)
    }

    fun buildSummary(
        date: LocalDate,
        now: Instant,
        zone: TimeZone,
        settings: PrayerSettings,
        prayedSet: Set<PrayerName>,
    ): PrayerDaySummary {
        val calculated = calculate(date, zone, settings)
        val slots = PrayerName.entries.map { prayer ->
            PrayerTimeSlot(
                prayer = prayer,
                time = calculated.times.getValue(prayer),
                prayed = prayer.isObligatory && prayer in prayedSet,
            )
        }
        val preset = EgyptAndArabCities.findById(settings.cityId)
        val nameEn = preset?.nameEn ?: settings.customName.ifBlank { "Custom Location" }
        val nameAr = preset?.nameAr ?: settings.customName.ifBlank { "موقع مخصص" }
        return PrayerDaySummary(
            date = date,
            cityId = settings.cityId,
            cityNameEn = nameEn,
            cityNameAr = nameAr,
            slots = slots,
            next = nextPrayer(now, zone, settings),
            prayedCount = prayedSet.count { it.isObligatory },
            obligatoryCount = PrayerName.entries.count { it.isObligatory },
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        val y = if (month <= 2) year - 1 else year
        val m = if (month <= 2) month + 12 else month
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(julianInstant: Double): Pair<Double, Double> {
        val d = julianInstant - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        var eqt = q / 15.0 - fixHour(ra)
        while (eqt > 12.0) eqt -= 24.0
        while (eqt < -12.0) eqt += 24.0
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        return decl to eqt
    }

    private fun midDay(julianInstant: Double): Double = 12.0 - sunPosition(julianInstant).second

    private fun sunAngleTime(
        jd: Double,
        dayFraction: Double,
        latitude: Double,
        depressionAngle: Double,
        ccw: Boolean,
    ): Double {
        val (decl, eqt) = sunPosition(jd + dayFraction)
        val noon = 12.0 - eqt
        val num = -sinDeg(depressionAngle) - sinDeg(decl) * sinDeg(latitude)
        val den = cosDeg(decl) * cosDeg(latitude)
        val ratio = if (abs(den) < 1e-9) 0.0 else (num / den).coerceIn(-1.0, 1.0)
        val offset = acosDeg(ratio) / 15.0
        return noon + if (ccw) -offset else offset
    }

    private fun asrTime(
        jd: Double,
        dayFraction: Double,
        latitude: Double,
        shadowFactor: Double,
    ): Double {
        val (decl, _) = sunPosition(jd + dayFraction)
        val depressionAngle = -atanDeg(1.0 / (shadowFactor + tanDeg(abs(latitude - decl))))
        return sunAngleTime(jd, dayFraction, latitude, depressionAngle, ccw = false)
    }

    private fun sinDeg(deg: Double): Double = sin(deg * PI / 180.0)
    private fun cosDeg(deg: Double): Double = cos(deg * PI / 180.0)
    private fun tanDeg(deg: Double): Double = tan(deg * PI / 180.0)
    private fun asinDeg(value: Double): Double = asin(value.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun acosDeg(value: Double): Double = acos(value.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun atanDeg(value: Double): Double = atan(value) * 180.0 / PI
    private fun atan2Deg(y: Double, x: Double): Double = atan2(y, x) * 180.0 / PI

    private fun fixAngle(deg: Double): Double {
        val mod = deg % 360.0
        return if (mod < 0.0) mod + 360.0 else mod
    }

    private fun fixHour(hour: Double): Double {
        val mod = hour % 24.0
        return if (mod < 0.0) mod + 24.0 else mod
    }
}
