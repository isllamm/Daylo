package app.daylo.core.ui

import app.daylo.core.common.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/**
 * Numbers, money and dates for the current language.
 * Arabic always uses Arabic-Indic digits (١٢٣) and Egyptian formats, whatever the phone's settings.
 */
expect object DayloFormat {
    fun number(value: Long, languageTag: String): String

    /** Digits only, no thousands separator: for text fields, where the user edits the number. */
    fun plainNumber(value: Long, languageTag: String): String
    fun money(amount: Money, languageTag: String, showPiasters: Boolean = true): String

    /** For example "Thursday, December 10" or "الخميس، ١٠ ديسمبر". */
    fun longDate(date: LocalDate, languageTag: String): String

    /**
     * [date] written with a CLDR skeleton, such as "dMMMM" ("10 December") or "MMMMy" ("December 2026").
     * The platform picks the right order and words for the language.
     */
    fun skeletonDate(date: LocalDate, skeleton: String, languageTag: String): String

    /** "EGP" in English, "ج.م.‏" in Arabic. */
    fun currencySymbol(languageTag: String): String
}

/** "10 December" or "١٠ ديسمبر". */
fun DayloFormat.dayMonth(date: LocalDate, languageTag: String): String = skeletonDate(date, "dMMMM", languageTag)

/** "10 Dec 2026", for dates outside this year. */
fun DayloFormat.dayMonthYear(date: LocalDate, languageTag: String): String = skeletonDate(date, "dMMMy", languageTag)

/** "December 2026". */
fun DayloFormat.monthYear(month: YearMonth, languageTag: String): String = skeletonDate(month.firstDay, "MMMMy", languageTag)

/** "S" for Sunday, "ح" in Arabic. */
fun DayloFormat.weekdayNarrow(date: LocalDate, languageTag: String): String = skeletonDate(date, "EEEEE", languageTag)

/** BCP 47 tag used by the formatters: Arabic is pinned to Egypt and Arabic-Indic digits. */
internal fun formattingTag(languageTag: String): String =
    if (isArabic(languageTag)) "ar-EG-u-nu-arab" else languageTag
