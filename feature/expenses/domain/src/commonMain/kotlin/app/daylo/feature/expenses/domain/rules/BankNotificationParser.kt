package app.daylo.feature.expenses.domain.rules

import app.daylo.core.common.Money
import app.daylo.feature.expenses.domain.model.ParsedBankNotification

/**
 * Pure-Kotlin offline parser for Egyptian bank, card, InstaPay, and mobile-wallet notifications.
 * Runs strictly on-device with zero network calls and zero `READ_SMS` permission.
 * Drops OTPs, failed/declined alerts, and incoming deposits immediately.
 */
object BankNotificationParser {
    private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    private val NEGATIVE_KEYWORDS = listOf(
        "otp", "one-time", "verification", "verify code", "security code", "passcode", "password",
        "pin code", "login code", "كود", "رمز التحقق", "كلمة سر", "رقم سري", "تأكيد الدخول",
        "declined", "failed", "unsuccessful", "rejected", "cancelled", "canceled", "insufficient",
        "reversed", "مرفوضة", "مرفوض", "فشل", "فشلت", "رصيد غير كاف", "تم الغاء", "ملغاة",
    )

    private val CREDIT_ONLY_KEYWORDS = listOf(
        "credited", "salary", "refund", "cashback", "received from", "you received",
        "تم إيداع", "تم ايداع", "ايداع", "إيداع", "تحويل وارد", "تم استلام", "استلمت", "مرتجع",
    )

    private val DEBIT_KEYWORDS = listOf(
        "purchase", "debited", "charged", "spent", "paid", "payment", "transfer to", "sent",
        "withdrawn", "withdrawal", "pos", "خصم", "تم خصم", "شراء", "دفع", "سحب", "تم تحويل",
        "حولت", "مدفوعات", "معاملة", "مشتريات", "سداد",
    )

    private data class ProviderRule(val name: String, val tokens: List<String>)

    private val PROVIDERS = listOf(
        ProviderRule("InstaPay", listOf("instapay", "انستاباي", "إنستاباي", "ipn")),
        ProviderRule("Telda", listOf("telda", "تيلدا")),
        ProviderRule("Vodafone Cash", listOf("vodafone cash", "vf cash", "فودافون كاش", "vf-cash")),
        ProviderRule("Orange Cash", listOf("orange cash", "أورنج كاش", "اورنج كاش")),
        ProviderRule("Etisalat Cash", listOf("etisalat cash", "e& money", "اتصالات كاش")),
        ProviderRule("WE Pay", listOf("we pay", "wepay")),
        ProviderRule("Fawry", listOf("fawry", "فوري")),
        ProviderRule("ValU", listOf("valu", "فاليو")),
        ProviderRule("Sympl", listOf("sympl", "سيمبل")),
        ProviderRule("CIB", listOf("cib", "commercial international")),
        ProviderRule("NBE", listOf("nbe", "alahly", "al ahly", "الأهلي", "الاهلي", "national bank of egypt")),
        ProviderRule("Banque Misr", listOf("banque misr", "bm ", "بنك مصر", "banquemisr")),
        ProviderRule("QNB", listOf("qnb", "الاهلي قطر", "قطر الوطني")),
        ProviderRule("AlexBank", listOf("alexbank", "bank of alexandria", "بنك الإسكندرية", "بنك الاسكندرية")),
        ProviderRule("AAIB", listOf("aaib", "arab african", "العربي الأفريقي", "العربي الافريقي")),
        ProviderRule("FABMISR", listOf("fabmisr", "fab misr", "أبوظبي الأول", "ابوظبي الاول")),
        ProviderRule("ADIB", listOf("adib", "أبوظبي الإسلامي", "ابوظبي الاسلامي")),
        ProviderRule("HSBC", listOf("hsbc")),
        ProviderRule("Credit Agricole", listOf("credit agricole", "كريدي أجريكول", "كريدي اجريكول")),
    )

    private val AMOUNT_PATTERNS = listOf(
        Regex("""(?:egp|l\.?e\.?|ج\.?\s?م|جنيه(?:\s+مصري)?)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE),
        Regex("""([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(?:egp|l\.?e\.?|ج\.?\s?م|جنيه(?:\s+مصري)?)""", RegexOption.IGNORE_CASE),
    )

    private val MERCHANT_PATTERNS = listOf(
        Regex("""(?:\bat\b|\bfrom merchant\b)\s+([A-Za-z0-9\u0600-\u06FF&'._\- ]{2,36})""", RegexOption.IGNORE_CASE),
        Regex("""(?:لدى|عند|باسم)\s+([\u0600-\u06FFA-Za-z0-9&'._\- ]{2,36})"""),
        Regex("""(?:\bto\b|\bfor\b)\s+([A-Za-z0-9\u0600-\u06FF&'._\- ]{2,36})""", RegexOption.IGNORE_CASE),
        Regex("""(?:لـ|إلى|الى)\s+([\u0600-\u06FFA-Za-z0-9&'._\- ]{2,36})"""),
    )

    private val CATEGORY_HINTS = listOf(
        BuiltInCategories.FOOD to listOf(
            "starbucks", "costa", "cilantro", "tbs", "dunkin", "talabat", "breadfast", "elmenus",
            "carrefour", "hyper", "seoudi", "spinneys", "metro market", "kfc", "mcdonald", "burger",
            "karam el sham", "restaurant", "cafe", "coffee", "bakery", "مطعم", "كافيه", "قهوة", "سوبر ماركت",
        ),
        BuiltInCategories.TRANSPORT to listOf(
            "uber", "careem", "indrive", "didi", "swvl", "total", "mobil", "chillout", "wataniya",
            "shell", "fuel", "petrol", "metro", "parking", "بنزين", "وقود", "مواصلات", "اوبر", "أوبر", "كريم",
        ),
        BuiltInCategories.BILLS to listOf(
            "we ", "telecom egypt", "vodafone", "orange", "etisalat", "internet", "electricity",
            "water bill", "gas bill", "fawry", "كهرباء", "غاز", "انترنت", "إنترنت", "فاتورة", "شحن",
        ),
        BuiltInCategories.HEALTH to listOf(
            "pharmacy", "el ezaby", "ezaby", "seif", "roshdy", "hospital", "clinic", "lab",
            "صيدلية", "العزبي", "سيف", "مستشفى", "عيادة", "تحاليل",
        ),
        BuiltInCategories.FUN to listOf(
            "netflix", "spotify", "apple", "google play", "youtube", "cinema", "vox", "playstation",
            "steam", "gym", "gold's", "سينما", "جيم",
        ),
        BuiltInCategories.HOME to listOf(
            "ikea", "amazon", "noon", "jumia", "b.tech", "btech", "home", "rent", "إيجار", "ايجار",
        ),
    )

    fun parse(
        packageName: String,
        title: String,
        text: String,
        timestampMillis: Long,
    ): ParsedBankNotification? {
        val rawCombined = listOf(title, text).filter { it.isNotBlank() }.joinToString(" ").trim()
        if (rawCombined.isEmpty()) return null

        val normalized = normalizeDigits(rawCombined)
        val lower = normalized.lowercase()
        val pkgLower = packageName.lowercase()

        // 1. Immediately discard OTP, security, failed, or declined notifications.
        if (NEGATIVE_KEYWORDS.any { it in lower }) return null

        // 2. Must match a known Egyptian bank, wallet, or InstaPay provider.
        val provider = detectProvider(pkgLower, lower) ?: return null
        return parseWithProvider(normalized, lower, provider, timestampMillis)
    }

    /**
     * Parses manually pasted bank/card/wallet SMS or notification text.
     * Applies the exact same OTP, declined, and deposit filters, falling back to `"Card / Bank"`
     * when the sender name is not included in the pasted message body.
     */
    fun parsePastedText(
        text: String,
        timestampMillis: Long,
    ): ParsedBankNotification? {
        val raw = text.trim()
        if (raw.isEmpty()) return null

        val normalized = normalizeDigits(raw)
        val lower = normalized.lowercase()
        if (NEGATIVE_KEYWORDS.any { it in lower }) return null

        val provider = detectProvider("", lower) ?: "Card / Bank"
        return parseWithProvider(normalized, lower, provider, timestampMillis)
    }

    private fun parseWithProvider(
        normalized: String,
        lower: String,
        provider: String,
        timestampMillis: Long,
    ): ParsedBankNotification? {
        // Reject incoming deposits/credits unless an explicit debit/purchase marker exists.
        val isDebit = DEBIT_KEYWORDS.any { it in lower }
        val isCredit = CREDIT_ONLY_KEYWORDS.any { it in lower }
        if (isCredit && !isDebit) return null
        if (!isDebit) return null

        // Extract amount strictly into Long piasters (no Double/Float arithmetic).
        val piasters = extractPiasters(normalized) ?: return null
        if (piasters <= 0L) return null

        // Extract clean merchant name and infer category.
        val merchant = extractMerchant(normalized) ?: provider
        val categoryKey = inferCategory(merchant, lower)
        // Dedupe within 2-minute buckets to ignore duplicate stacked push notifications.
        val bucket = timestampMillis / 120_000L
        val dedupeKey = "${provider.lowercase()}:${piasters}:${merchant.lowercase().take(24)}:$bucket"

        return ParsedBankNotification(
            provider = provider,
            merchant = merchant,
            amount = Money(piasters),
            suggestedCategoryKey = categoryKey,
            dedupeKey = dedupeKey,
        )
    }

    private fun detectProvider(pkgLower: String, textLower: String): String? =
        PROVIDERS.firstOrNull { rule ->
            rule.tokens.any { token -> token in textLower || token in pkgLower }
        }?.name

    private fun extractPiasters(text: String): Long? {
        for (pattern in AMOUNT_PATTERNS) {
            val match = pattern.find(text) ?: continue
            val raw = match.groupValues[1].replace(",", "")
            val parsed = parseDecimalToPiasters(raw)
            if (parsed != null && parsed > 0L) return parsed
        }
        return null
    }

    private fun parseDecimalToPiasters(raw: String): Long? {
        val parts = raw.split('.')
        if (parts.size > 2) return null
        val whole = parts[0].toLongOrNull() ?: return null
        val fracStr = parts.getOrNull(1).orEmpty().take(2).padEnd(2, '0')
        val frac = fracStr.toLongOrNull() ?: return null
        return whole * 100L + frac
    }

    private fun extractMerchant(text: String): String? {
        for (pattern in MERCHANT_PATTERNS) {
            val candidate = pattern.find(text)?.groupValues?.getOrNull(1) ?: continue
            val cleaned = candidate
                .split(Regex("""\s+(?:on|using|card|ending|via|avail|available|bal|balance|في|بتاريخ|من|بطاقة|الرصيد)\b""", RegexOption.IGNORE_CASE))
                .firstOrNull()
                ?.trim(' ', '.', ',', ':', '-', '،')
                .orEmpty()
            if (cleaned.length >= 2 && cleaned.any { it.isLetter() }) {
                return cleaned.take(36)
            }
        }
        return null
    }

    private fun inferCategory(merchant: String, fullLower: String): String {
        val target = (merchant + " " + fullLower).lowercase()
        for ((key, keywords) in CATEGORY_HINTS) {
            if (keywords.any { it in target }) return key
        }
        return BuiltInCategories.FOOD
    }

    private fun normalizeDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            val idx = ARABIC_DIGITS.indexOf(ch)
            append(if (idx >= 0) ('0' + idx) else ch)
        }
    }
}
