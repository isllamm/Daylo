package app.daylo.core.ui

import app.daylo.core.common.AppConfig
import app.daylo.core.common.Money
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Currency
import java.util.Locale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** JVM is only used for tests; formats follow the JDK's CLDR data. */
actual object DayloFormat {
    private fun locale(languageTag: String): Locale = Locale.forLanguageTag(formattingTag(languageTag))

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

    /** The JDK has no skeletons, so this turns the few Daylo uses into patterns. */
    actual fun skeletonDate(date: LocalDate, skeleton: String, languageTag: String): String {
        val locale = locale(languageTag)
        val pattern = when (skeleton) {
            "EEEEdMMMM" -> "EEEE d MMMM"
            "dMMMM" -> "d MMMM"
            "dMMMy" -> "d MMM y"
            "MMMMy" -> "MMMM y"
            "EEEEE" -> "EEEEE"
            else -> skeleton
        }
        return java.time.LocalDate.of(date.year, date.month.number, date.day)
            .format(DateTimeFormatter.ofPattern(pattern, locale).withDecimalStyle(DecimalStyle.of(locale)))
    }
}
