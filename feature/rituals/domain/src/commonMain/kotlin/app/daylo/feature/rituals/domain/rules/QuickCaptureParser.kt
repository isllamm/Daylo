package app.daylo.feature.rituals.domain.rules

import app.daylo.core.common.Money
import app.daylo.feature.rituals.domain.model.CaptureDraft

/**
 * Zero-latency offline parser turning English or Arabic quick-capture text into typed actions.
 * Examples:
 * - "200 fuel, 85 coffee, pay internet 420" -> 3 Expense drafts
 * - "500ml water" / "250 مل مية" -> Water draft
 * - "call doctor after asr" -> Task draft anchored to Asr
 * - "note: buy olive oil" / "ملاحظة: شراء زيت" -> Note draft
 */
object QuickCaptureParser {
    private val splitRegex = Regex("[,;\\n،؛]+")
    private val waterRegex = Regex(
        """(?i)(?:(\d+(?:\.\d+)?)\s*(ml|l|ملي|مل|لتر)(?=\s|$).*?(water|ماء|مية|مياه)?|(water|ماء|مية|مياه)\s*(\d+(?:\.\d+)?)\s*(ml|l|ملي|مل|لتر)?)""",
    )
    private val notePrefixRegex = Regex("""(?i)^(note|ملاحظة|ملحوظة)\s*[:\-]\s*(.+)$""")
    private val expenseNumberRegex = Regex("""(?i)(?:egp|le|l\.e\.|ج\.م|جنيه|جنيه مصري)?\s*(\d{1,6}(?:[.,]\d{1,2})?)\s*(?:egp|le|l\.e\.|ج\.م|جنيه|جنيه مصري)?""")
    private val prayerAnchors = listOf(
        "Fajr" to listOf("fajr", "الفجر", "فجر"),
        "Dhuhr" to listOf("dhuhr", "zuhr", "الظهر", "ظهر"),
        "Asr" to listOf("asr", "العصر", "عصر"),
        "Maghrib" to listOf("maghrib", "المغرب", "مغرب"),
        "Isha" to listOf("isha", "العشاء", "عشاء"),
    )
    private val currencyHints = listOf("egp", "le", "l.e.", "ج.م", "جنيه", "paid", "pay", "spent", "دفعت", "صرفت", "شراء", "فاتورة", "قهوة", "بنزين")
    private val taskHints = listOf("call", "send", "buy", "email", "book", "finish", "review", "read", "study", "pray", "اتصل", "ارسل", "أرسل", "راجع", "اقرأ", "مراجعة", "مكالمة")

    fun parse(input: String): List<CaptureDraft> {
        val normalized = normalizeDigits(input).trim()
        if (normalized.isEmpty()) return emptyList()
        return splitRegex.split(normalized)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull(::parseSegment)
    }

    private fun parseSegment(raw: String): CaptureDraft? {
        val noteMatch = notePrefixRegex.find(raw)
        if (noteMatch != null) {
            val text = noteMatch.groupValues[2].trim()
            return if (text.isNotEmpty()) CaptureDraft.Note(text) else null
        }

        val water = parseWater(raw)
        if (water != null) return water

        val lower = raw.lowercase()
        val hasCurrencyHint = currencyHints.any { lower.contains(it) }
        val hasTaskVerb = taskHints.any { lower.startsWith("$it ") || lower == it }
        val numMatch = expenseNumberRegex.find(raw)
        if (numMatch != null && (!hasTaskVerb || hasCurrencyHint)) {
            val numericText = numMatch.groupValues[1].replace(',', '.')
            val amount = parseMoney(numericText)
            val rest = raw.removeRange(numMatch.range)
                .replace(Regex("""(?i)\b(egp|le|l\.e\.|paid|pay|spent)\b|ج\.م|جنيه مصري|جنيه|دفعت|صرفت"""), " ")
                .replace(Regex("\\s+"), " ")
                .trim(' ', '-', ':')
            // Treat as expense when there is a meaningful description alongside the number,
            // or an explicit currency hint (so "read 20 pages" stays a Task).
            val looksLikeQuantity = Regex("""(?i)\b(pages?|mins?|minutes?|hours?|km|kg|sets?|reps?|صفحة|صفحات|دقيقة|دقائق|ساعة|مرات)\b""").containsMatchIn(rest)
            if (amount != null && amount.piasters > 0 && !looksLikeQuantity && (rest.isNotEmpty() || hasCurrencyHint)) {
                return CaptureDraft.Expense(
                    amount = amount,
                    note = rest.ifEmpty { raw },
                )
            }
        }

        val anchor = prayerAnchors.firstOrNull { (_, keys) ->
            keys.any { lower.contains(it) }
        }?.first
        return CaptureDraft.Task(title = raw, anchorPrayer = anchor)
    }

    private fun parseWater(raw: String): CaptureDraft.Water? {
        val m = waterRegex.find(raw) ?: return null
        val lower = raw.lowercase()
        val mentionsWater = listOf("water", "ماء", "مية", "مياه").any { lower.contains(it) }
        val unitText = m.groupValues[2].ifEmpty { m.groupValues[6] }.lowercase()
        if (!mentionsWater && unitText != "ml" && unitText != "مل" && unitText != "ملي") return null
        val valueStr = m.groupValues[1].ifEmpty { m.groupValues[5] }.replace(',', '.')
        val num = valueStr.toDoubleOrNull() ?: return null
        val ml = when (unitText) {
            "l", "لتر" -> (num * 1000.0).toInt()
            else -> num.toInt()
        }
        return if (ml in 50..5000) CaptureDraft.Water(ml) else null
    }

    private fun parseMoney(decimalText: String): Money? {
        val parts = decimalText.split('.')
        val whole = parts.getOrNull(0)?.toLongOrNull() ?: return null
        val frac = when (val f = parts.getOrNull(1)) {
            null -> 0L
            else -> f.padEnd(2, '0').take(2).toLongOrNull() ?: return null
        }
        return Money(whole * 100L + frac)
    }

    private fun normalizeDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> append('0' + (ch - '٠'))
                in '۰'..'۹' -> append('0' + (ch - '۰'))
                '٫' -> append('.')
                else -> append(ch)
            }
        }
    }
}
