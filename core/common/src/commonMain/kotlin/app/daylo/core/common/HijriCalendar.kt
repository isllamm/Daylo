package app.daylo.core.common

import kotlinx.datetime.LocalDate

/**
 * Pure-Kotlin tabular Islamic (Kuwaiti) calendar converter — 100% offline, zero platform APIs.
 */
data class HijriDate(val year: Int, val month: Int, val day: Int) {
    fun formatEn(): String = "$day ${MONTHS_EN.getOrElse(month - 1) { "" }} $year AH"

    fun formatAr(formatNumber: (Long) -> String): String =
        "${formatNumber(day.toLong())} ${MONTHS_AR.getOrElse(month - 1) { "" }} ${formatNumber(year.toLong())} هـ"

    companion object {
        private val MONTHS_EN = listOf(
            "Muharram", "Safar", "Rabi’ I", "Rabi’ II",
            "Jumada I", "Jumada II", "Rajab", "Sha’ban",
            "Ramadan", "Shawwal", "Dhu al-Qi’dah", "Dhu al-Hijjah",
        )
        private val MONTHS_AR = listOf(
            "محرّم", "صفر", "ربيع الأول", "ربيع الآخر",
            "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
            "رمضان", "شوّال", "ذو القعدة", "ذو الحجة",
        )

        /** Converts a Gregorian [LocalDate] to [HijriDate] using the Kuwaiti tabular algorithm. */
        fun fromGregorian(date: LocalDate): HijriDate {
            val jdn = date.toEpochDays() + 2_440_588L
            var l = jdn - 1_948_440L + 10_632L
            val n = (l - 1L) / 10_631L
            l = l - 10_631L * n + 354L
            val j = ((10_985L - l) / 5_316L) * ((50L * l) / 17_719L) +
                (l / 5_670L) * ((43L * l) / 15_238L)
            l = l - ((30L - j) / 15L) * ((17_719L * j) / 50L) -
                (j / 16L) * ((15_238L * j) / 43L) + 29L
            val month = ((24L * l) / 709L).toInt().coerceIn(1, 12)
            val day = (l - (709L * month) / 24L).toInt().coerceIn(1, 30)
            val year = (30L * n + j - 30L).toInt()
            return HijriDate(year = year, month = month, day = day)
        }
    }
}
