package app.daylo.feature.prayer.api

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Daily prayer slots in chronological order; [Sunrise] is informational rather than obligatory. */
enum class PrayerName(val isObligatory: Boolean) {
    Fajr(true),
    Sunrise(false),
    Dhuhr(true),
    Asr(true),
    Maghrib(true),
    Isha(true),
}

data class PrayerTimeSlot(
    val prayer: PrayerName,
    val time: LocalTime,
    val prayed: Boolean,
)

data class NextPrayerInfo(
    val prayer: PrayerName,
    val date: LocalDate,
    val time: LocalTime,
)

data class PrayerDaySummary(
    val date: LocalDate,
    val cityId: String,
    val cityNameEn: String,
    val cityNameAr: String,
    val slots: List<PrayerTimeSlot>,
    val next: NextPrayerInfo?,
    val prayedCount: Int,
    val obligatoryCount: Int,
)

/** Cross-feature read/log port used by Today, Home Widget, and Assistant. */
interface PrayerToday {
    fun observeDay(date: LocalDate): Flow<PrayerDaySummary>
    suspend fun setPrayed(date: LocalDate, prayer: PrayerName, prayed: Boolean)
}
