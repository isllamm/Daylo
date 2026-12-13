package app.daylo.feature.assistant.domain.rules

import app.daylo.core.common.Money

/** Parses formatted currency strings (Western or Arabic-Indic numerals) into integer piasters without floating point. */
object MoneyStringParser {
    private const val MAX_POUNDS_DIGITS = 9

    fun parseEgp(raw: String?): Money? {
        if (raw.isNullOrBlank()) return null
        val normalized = buildString(raw.length) {
            for (ch in raw.trim()) {
                when (ch) {
                    in '\u0660'..'\u0669' -> append('0' + (ch.code - '\u0660'.code))
                    in '\u06F0'..'\u06F9' -> append('0' + (ch.code - '\u06F0'.code))
                    '\u066B' -> append('.')
                    '\u066C' -> append(',')
                    else -> append(ch)
                }
            }
        }
        val firstDigit = normalized.indexOfFirst { it.isDigit() }
        if (firstDigit < 0) return null
        if (firstDigit > 0 && normalized[firstDigit - 1] == '-') return null

        val token = buildString {
            for (i in firstDigit until normalized.length) {
                val ch = normalized[i]
                if (ch.isDigit() || ch == '.' || ch == ',') append(ch)
                else break
            }
        }
        if (token.isEmpty()) return null

        val canonical = when {
            '.' in token -> token.replace(",", "")
            token.count { it == ',' } == 1 && token.substringAfter(',').length in 1..2 -> token.replace(',', '.')
            else -> token.replace(",", "")
        }

        val dot = canonical.indexOf('.')
        val wholeStr = if (dot < 0) canonical else canonical.substring(0, dot)
        val fracRaw = if (dot < 0) "" else canonical.substring(dot + 1)
        if (wholeStr.isEmpty() && fracRaw.isEmpty()) return null
        if (wholeStr.length > MAX_POUNDS_DIGITS) return null
        if (!wholeStr.all { it.isDigit() } || !fracRaw.all { it.isDigit() }) return null

        val pounds = if (wholeStr.isEmpty()) 0L else wholeStr.toLongOrNull() ?: return null
        val piasters = fracRaw.take(2).padEnd(2, '0').toLongOrNull() ?: 0L
        val total = pounds * 100L + piasters
        return if (total > 0L) Money(total) else null
    }
}
