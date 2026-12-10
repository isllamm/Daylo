package app.daylo.core.ui

import app.daylo.core.common.Money
import kotlinx.datetime.LocalDate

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
}

/** BCP 47 tag used by the formatters: Arabic is pinned to Egypt and Arabic-Indic digits. */
internal fun formattingTag(languageTag: String): String =
    if (isArabic(languageTag)) "ar-EG-u-nu-arab" else languageTag
