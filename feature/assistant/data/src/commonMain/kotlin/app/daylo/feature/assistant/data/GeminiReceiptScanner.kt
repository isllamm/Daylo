package app.daylo.feature.assistant.data

import app.daylo.core.ai.AiClient
import app.daylo.core.ai.AiConfigRepository
import app.daylo.core.ai.AiContentPart
import app.daylo.core.ai.AiError
import app.daylo.core.ai.AiRequest
import app.daylo.core.ai.AiResult
import app.daylo.core.ai.AiStep
import app.daylo.feature.assistant.api.ReceiptScanCategory
import app.daylo.feature.assistant.api.ReceiptScanData
import app.daylo.feature.assistant.api.ReceiptScanResult
import app.daylo.feature.assistant.api.ReceiptScanner
import app.daylo.feature.assistant.domain.rules.MoneyStringParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class GeminiReceiptScanner(
    private val configRepository: AiConfigRepository,
    private val aiClient: AiClient,
) : ReceiptScanner {

    override fun observeReady(): Flow<Boolean> =
        configRepository.config.map { it.enabled && it.hasApiKey }

    override suspend fun scan(
        jpegBytes: ByteArray,
        categories: List<ReceiptScanCategory>,
        today: LocalDate,
        languageTag: String,
    ): ReceiptScanResult {
        val config = configRepository.config.first()
        if (!config.enabled) return ReceiptScanResult.AiDisabled
        if (!config.hasApiKey) return ReceiptScanResult.MissingApiKey

        val categoryList = categories.joinToString("; ") { "${it.id}:${it.name}" }
        val langHint = if (languageTag.lowercase().startsWith("ar")) "Arabic" else "English"
        val prompt = buildString {
            appendLine("Read this receipt image and extract the expense details.")
            appendLine("Today's date is $today. Currency is EGP unless clearly shown otherwise.")
            appendLine("Write merchant and short note in $langHint matching the receipt text.")
            if (categoryList.isNotEmpty()) {
                appendLine("Pick the best matching category_id from: [$categoryList], or null if unsure.")
            }
            append("Leave amount_text empty if no total is readable.")
        }

        val request = AiRequest(
            model = config.model,
            systemInstruction = "Extract receipt totals and metadata accurately as JSON. Never invent numbers that are not visible.",
            steps = listOf(
                AiStep.UserInput(
                    listOf(
                        AiContentPart.JpegImage(jpegBytes),
                        AiContentPart.Text(prompt),
                    ),
                ),
            ),
            responseJsonSchema = receiptSchema,
            store = false,
        )

        return when (val result = aiClient.generate(request)) {
            is AiResult.Failure -> result.error.toReceiptScanError()
            is AiResult.Success -> {
                val obj = parseJsonObject(result.value.text) ?: return ReceiptScanResult.Failed
                val amount = MoneyStringParser.parseEgp(obj.str("amount_text"))
                val parsedDate = parseLocalDateIso(obj.str("date_iso"))?.let { minOf(it, today) }
                val merchant = obj.str("merchant").trim()
                val rawNote = obj.str("note").trim()
                val note = (rawNote.ifBlank { merchant }).take(MAX_NOTE_LENGTH)
                val catId = obj.longOrNull("category_id")?.takeIf { id -> categories.any { it.id == id } }
                if (amount == null && note.isEmpty() && parsedDate == null && catId == null) {
                    ReceiptScanResult.Failed
                } else {
                    ReceiptScanResult.Success(
                        ReceiptScanData(
                            amount = amount,
                            date = parsedDate,
                            note = note,
                            suggestedCategoryId = catId,
                            merchant = merchant,
                        ),
                    )
                }
            }
        }
    }

    private fun AiError.toReceiptScanError(): ReceiptScanResult = when (this) {
        AiError.Disabled -> ReceiptScanResult.AiDisabled
        AiError.MissingApiKey -> ReceiptScanResult.MissingApiKey
        is AiError.RateLimited -> ReceiptScanResult.RateLimited(retryAfterSeconds)
        AiError.Offline, AiError.Timeout -> ReceiptScanResult.Offline
        else -> ReceiptScanResult.Failed
    }

    private companion object {
        const val MAX_NOTE_LENGTH = 80

        val receiptSchema = buildJsonObject {
            put("type", "object")
            put(
                "properties",
                buildJsonObject {
                    put("amount_text", jsonStringProp("Final total amount in digits with optional decimal, e.g. 145.50, or empty string."))
                    put("date_iso", jsonStringProp("Receipt date in YYYY-MM-DD format, or empty string if unreadable."))
                    put("merchant", jsonStringProp("Store or vendor name, or empty string."))
                    put("note", jsonStringProp("Short summary of what was bought (max 60 chars)."))
                    put("category_id", jsonIntOrNullProp("Matching numeric category id from the provided list, or null."))
                },
            )
            put(
                "required",
                buildJsonArray {
                    add(JsonPrimitive("amount_text"))
                    add(JsonPrimitive("date_iso"))
                    add(JsonPrimitive("merchant"))
                    add(JsonPrimitive("note"))
                    add(JsonPrimitive("category_id"))
                },
            )
        }
    }
}
