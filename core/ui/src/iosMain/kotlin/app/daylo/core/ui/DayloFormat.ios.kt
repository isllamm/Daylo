package app.daylo.core.ui

import app.daylo.core.common.AppConfig
import app.daylo.core.common.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toNSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDecimalNumber
import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterCurrencyStyle
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.NSTimeZone
import platform.Foundation.timeZoneWithName

actual object DayloFormat {
    /** "ar-EG-u-nu-arab" becomes the Apple identifier "ar_EG@numbers=arab". */
    private fun locale(languageTag: String): NSLocale {
        val tag = formattingTag(languageTag)
        val identifier = if (tag.startsWith("ar-EG")) "ar_EG@numbers=arab" else tag.replace('-', '_')
        return NSLocale(localeIdentifier = identifier)
    }

    actual fun number(value: Long, languageTag: String): String {
        val format = NSNumberFormatter().apply {
            locale = locale(languageTag)
            numberStyle = NSNumberFormatterDecimalStyle
            maximumFractionDigits = 0u
        }
        return format.stringFromNumber(NSNumber(longLong = value)) ?: value.toString()
    }

    actual fun plainNumber(value: Long, languageTag: String): String {
        val format = NSNumberFormatter().apply {
            locale = locale(languageTag)
            numberStyle = NSNumberFormatterDecimalStyle
            usesGroupingSeparator = false
            maximumFractionDigits = 0u
        }
        return format.stringFromNumber(NSNumber(longLong = value)) ?: value.toString()
    }

    actual fun money(amount: Money, languageTag: String, showPiasters: Boolean): String {
        val digits = if (showPiasters) 2uL else 0uL
        val format = NSNumberFormatter().apply {
            locale = locale(languageTag)
            numberStyle = NSNumberFormatterCurrencyStyle
            currencyCode = AppConfig.CURRENCY_CODE
            minimumFractionDigits = digits
            maximumFractionDigits = digits
        }
        return format.stringFromNumber(NSDecimalNumber(string = amount.toPlainString())) ?: amount.toPlainString()
    }

    actual fun longDate(date: LocalDate, languageTag: String): String = skeletonDate(date, "EEEEdMMMM", languageTag)

    actual fun currencySymbol(languageTag: String): String {
        val format = NSNumberFormatter().apply {
            locale = locale(languageTag)
            numberStyle = NSNumberFormatterCurrencyStyle
            currencyCode = AppConfig.CURRENCY_CODE
        }
        return format.currencySymbol
    }

    actual fun skeletonDate(date: LocalDate, skeleton: String, languageTag: String): String {
        val format = NSDateFormatter().apply {
            locale = locale(languageTag)
            timeZone = NSTimeZone.timeZoneWithName("UTC")!!
            setLocalizedDateFormatFromTemplate(skeleton)
        }
        return format.stringFromDate(date.atTime(12, 0).toInstant(TimeZone.UTC).toNSDate())
    }
}
