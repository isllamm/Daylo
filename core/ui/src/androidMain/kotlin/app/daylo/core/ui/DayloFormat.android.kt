package app.daylo.core.ui

import android.icu.text.DateTimePatternGenerator
import android.icu.text.NumberFormat
import android.icu.text.SimpleDateFormat
import android.icu.util.Calendar
import android.icu.util.Currency
import android.icu.util.TimeZone
import android.icu.util.ULocale
import app.daylo.core.common.AppConfig
import app.daylo.core.common.Money
import java.math.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

actual object DayloFormat {
    private fun locale(languageTag: String) = ULocale.forLanguageTag(formattingTag(languageTag))

    actual fun number(value: Long, languageTag: String): String =
        NumberFormat.getIntegerInstance(locale(languageTag)).format(value)

    actual fun plainNumber(value: Long, languageTag: String): String =
        NumberFormat.getIntegerInstance(locale(languageTag)).apply { isGroupingUsed = false }.format(value)

    actual fun money(amount: Money, languageTag: String, showPiasters: Boolean): String {
        val format = NumberFormat.getCurrencyInstance(locale(languageTag))
        format.currency = Currency.getInstance(AppConfig.CURRENCY_CODE)
        val digits = if (showPiasters) 2 else 0
        format.minimumFractionDigits = digits
        format.maximumFractionDigits = digits
        return format.format(BigDecimal(amount.toPlainString()))
    }

    actual fun longDate(date: LocalDate, languageTag: String): String = skeletonDate(date, "EEEEdMMMM", languageTag)

    actual fun currencySymbol(languageTag: String): String =
        Currency.getInstance(AppConfig.CURRENCY_CODE).getSymbol(locale(languageTag))

    actual fun skeletonDate(date: LocalDate, skeleton: String, languageTag: String): String {
        val locale = locale(languageTag)
        val utc = TimeZone.getTimeZone("UTC")
        val pattern = DateTimePatternGenerator.getInstance(locale).getBestPattern(skeleton)
        val format = SimpleDateFormat(pattern, locale).apply { timeZone = utc }
        val calendar = Calendar.getInstance(utc).apply {
            clear()
            set(date.year, date.month.number - 1, date.day, 12, 0)
        }
        return format.format(calendar.time)
    }
}
