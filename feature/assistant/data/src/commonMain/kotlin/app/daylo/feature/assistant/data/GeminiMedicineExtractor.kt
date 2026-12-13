package app.daylo.feature.assistant.data

import app.daylo.core.ai.AiClient
import app.daylo.core.ai.AiConfigRepository
import app.daylo.core.ai.AiContentPart
import app.daylo.core.ai.AiError
import app.daylo.core.ai.AiRequest
import app.daylo.core.ai.AiResult
import app.daylo.core.ai.AiStep
import app.daylo.feature.assistant.api.MedicineExtractResult
import app.daylo.feature.assistant.api.MedicineExtractor
import app.daylo.feature.assistant.api.MedicinePhotoData
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class GeminiMedicineExtractor(
    private val configRepository: AiConfigRepository,
    private val aiClient: AiClient,
) : MedicineExtractor {

    override suspend fun extract(
        jpegBytes: ByteArray,
        languageTag: String,
    ): MedicineExtractResult {
        val config = configRepository.config.first()
        if (!config.enabled) return MedicineExtractResult.AiDisabled
        if (!config.hasApiKey) return MedicineExtractResult.MissingApiKey

        val langHint = if (languageTag.lowercase().startsWith("ar")) "Arabic" else "English"
        val prompt = buildString {
            appendLine("Read this medicine box, label, or prescription image.")
            appendLine("Extract only printed medicine name, strength/dose label, reminder times if written, and duration if stated.")
            append("Respond in $langHint for dose notes while keeping official brand/generic names legible.")
        }

        val request = AiRequest(
            model = config.model,
            systemInstruction = "Read printed medicine information strictly as JSON. Never prescribe, diagnose, or invent missing dosages.",
            steps = listOf(
                AiStep.UserInput(
                    listOf(
                        AiContentPart.JpegImage(jpegBytes),
                        AiContentPart.Text(prompt),
                    ),
                ),
            ),
            responseJsonSchema = medicineSchema,
            store = false,
        )

        return when (val result = aiClient.generate(request)) {
            is AiResult.Failure -> result.error.toExtractError()
            is AiResult.Success -> {
                val obj = parseJsonObject(result.value.text) ?: return MedicineExtractResult.Failed
                val name = obj.str("name").trim()
                if (name.isEmpty()) return MedicineExtractResult.Failed
                val dose = obj.str("dose").trim()
                val times = obj.strArray("times_24h")
                    .mapNotNull(::parseLocalTime24)
                    .distinct()
                    .sorted()
                    .ifEmpty { listOf(LocalTime(9, 0)) }
                val durationDays = obj.intOrNull("duration_days")?.takeIf { it > 0 }
                val strongAlert = obj.boolOrNull("strong_alert") ?: false
                MedicineExtractResult.Success(
                    MedicinePhotoData(
                        name = name,
                        dose = dose,
                        times = times,
                        durationDays = durationDays,
                        strongAlert = strongAlert,
                    ),
                )
            }
        }
    }

    private fun AiError.toExtractError(): MedicineExtractResult = when (this) {
        AiError.Disabled -> MedicineExtractResult.AiDisabled
        AiError.MissingApiKey -> MedicineExtractResult.MissingApiKey
        is AiError.RateLimited -> MedicineExtractResult.RateLimited(retryAfterSeconds)
        AiError.Offline, AiError.Timeout -> MedicineExtractResult.Offline
        else -> MedicineExtractResult.Failed
    }

    private companion object {
        val medicineSchema = buildJsonObject {
            put("type", "object")
            put(
                "properties",
                buildJsonObject {
                    put("name", jsonStringProp("Printed medicine name."))
                    put("dose", jsonStringProp("Strength or dose text like '1 tablet' or '500 mg', or empty string."))
                    put("times_24h", jsonStringArrayProp("Explicit 24h schedule times like ['09:00', '21:00'] if written on label, else empty."))
                    put("duration_days", jsonIntOrNullProp("Course duration in days if explicitly stated, else null."))
                    put("strong_alert", jsonBoolProp("True only if instructions stress strict timing (e.g. antibiotic/critical)."))
                },
            )
            put(
                "required",
                buildJsonArray {
                    add(JsonPrimitive("name"))
                    add(JsonPrimitive("dose"))
                    add(JsonPrimitive("times_24h"))
                    add(JsonPrimitive("duration_days"))
                    add(JsonPrimitive("strong_alert"))
                },
            )
        }
    }
}
