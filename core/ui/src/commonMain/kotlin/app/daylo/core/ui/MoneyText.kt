package app.daylo.core.ui

import androidx.compose.runtime.Composable
import app.daylo.core.common.Money
import kotlin.math.abs

/** Reads and writes the text of a money box. Digits may be in any script ("12.50" or "١٢٫٥٠"). */
object MoneyInput {
    private const val MARKS = ".,٫"

    /** The amount in [text], or null when it is empty or not a number. */
    fun parse(text: CharSequence): Money? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val mark = trimmed.indexOfFirst { it in MARKS }
        val whole = if (mark < 0) trimmed else trimmed.subSequence(0, mark)
        val decimals = if (mark < 0) "" else trimmed.subSequence(mark + 1, trimmed.length)
        if (whole.length > 12 || decimals.length > 2) return null
        if (!whole.all { it.isDigit() } || !decimals.all { it.isDigit() }) return null
        if (whole.isEmpty() && decimals.isEmpty()) return null
        val pounds = whole.fold(0L) { total, char -> total * 10 + char.digitToInt() }
        val piasters = decimals.padEnd(2, '0').fold(0) { total, char -> total * 10 + char.digitToInt() }
        return Money(pounds * 100 + piasters)
    }

    /** Text to put back in a money box: "12.50", "12" or "١٢٫٥٠". */
    fun text(amount: Money, languageTag: String): String {
        val absolute = abs(amount.piasters)
        val pounds = DayloFormat.plainNumber(absolute / 100, languageTag)
        val piasters = (absolute % 100).toInt()
        if (piasters == 0) return pounds
        val mark = if (isArabic(languageTag)) "٫" else "."
        val tens = DayloFormat.plainNumber((piasters / 10).toLong(), languageTag)
        val ones = DayloFormat.plainNumber((piasters % 10).toLong(), languageTag)
        return pounds + mark + tens + ones
    }
}

/** "EGP 12.50" or "١٢٫٥٠ ج.م.‏" in the app's language. */
@Composable
fun moneyText(amount: Money, showPiasters: Boolean = true): String =
    DayloFormat.money(amount, LocalAppLocale.current, showPiasters)

/** Shows piasters only when there are some: "EGP 120" but "EGP 12.50". */
@Composable
fun moneyTextShort(amount: Money): String =
    DayloFormat.money(amount, LocalAppLocale.current, showPiasters = amount.piasters % 100 != 0L)

@Composable
fun currencySymbol(): String = DayloFormat.currencySymbol(LocalAppLocale.current)
