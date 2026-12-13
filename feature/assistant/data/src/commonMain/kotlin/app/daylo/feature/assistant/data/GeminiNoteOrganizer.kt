package app.daylo.feature.assistant.data

import app.daylo.core.ai.AiClient
import app.daylo.core.ai.AiConfigRepository
import app.daylo.core.ai.AiContentPart
import app.daylo.core.ai.AiError
import app.daylo.core.ai.AiRequest
import app.daylo.core.ai.AiResult
import app.daylo.core.ai.AiStep
import app.daylo.feature.assistant.api.NoteOrganizeData
import app.daylo.feature.assistant.api.NoteOrganizeResult
import app.daylo.feature.assistant.api.NoteOrganizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class GeminiNoteOrganizer(
    private val configRepository: AiConfigRepository,
    private val aiClient: AiClient,
) : NoteOrganizer {

    override fun observeReady(): Flow<Boolean> =
        configRepository.config.map { it.enabled && it.hasApiKey }

    override suspend fun organize(
        isLink: Boolean,
        title: String,
        body: String,
        url: String,
        existingTags: List<String>,
        languageTag: String,
    ): NoteOrganizeResult {
        val config = configRepository.config.first()
        if (!config.enabled) return NoteOrganizeResult.AiDisabled
        if (!config.hasApiKey) return NoteOrganizeResult.MissingApiKey

        val langHint = if (languageTag.lowercase().startsWith("ar")) "Arabic" else "English"
        val prompt = buildString {
            appendLine("Organize this ${if (isLink) "saved link" else "personal note"} cleanly in $langHint.")
            if (url.isNotBlank()) appendLine("URL: $url")
            if (title.isNotBlank()) appendLine("Current title: $title")
            if (body.isNotBlank()) appendLine("Content: ${body.take(4000)}")
            if (existingTags.isNotEmpty()) {
                appendLine("Prefer matching tags from user's existing tags when relevant: [${existingTags.take(40).joinToString(", ")}].")
            }
            append("Return JSON with suggested_title, summary (1-2 concise sentences), and up to 8 short lowercase tags.")
        }

        val request = AiRequest(
            model = config.model,
            systemInstruction = "Summarize notes and suggest concise normalized tags as strict JSON.",
            steps = listOf(AiStep.UserInput(listOf(AiContentPart.Text(prompt)))),
            responseJsonSchema = noteSchema,
            store = false,
        )

        return when (val result = aiClient.generate(request)) {
            is AiResult.Failure -> result.error.toOrganizeError()
            is AiResult.Success -> {
                val obj = parseJsonObject(result.value.text) ?: return NoteOrganizeResult.Failed
                val suggestedTitle = obj.str("suggested_title").trim().take(200)
                val summary = obj.str("summary").trim().take(500)
                val tags = obj.strArray("suggested_tags")
                    .map { it.trim().lowercase().replace(" ", "-").take(24) }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .take(8)
                if (suggestedTitle.isEmpty() && summary.isEmpty() && tags.isEmpty()) {
                    NoteOrganizeResult.Failed
                } else {
                    NoteOrganizeResult.Success(
                        NoteOrganizeData(
                            suggestedTitle = suggestedTitle,
                            summary = summary,
                            suggestedTags = tags,
                        ),
                    )
                }
            }
        }
    }

    private fun AiError.toOrganizeError(): NoteOrganizeResult = when (this) {
        AiError.Disabled -> NoteOrganizeResult.AiDisabled
        AiError.MissingApiKey -> NoteOrganizeResult.MissingApiKey
        is AiError.RateLimited -> NoteOrganizeResult.RateLimited(retryAfterSeconds)
        AiError.Offline, AiError.Timeout -> NoteOrganizeResult.Offline
        else -> NoteOrganizeResult.Failed
    }

    private companion object {
        val noteSchema = buildJsonObject {
            put("type", "object")
            put(
                "properties",
                buildJsonObject {
                    put("suggested_title", jsonStringProp("Short descriptive title for the note or link."))
                    put("summary", jsonStringProp("1-2 sentence takeaway or summary."))
                    put("suggested_tags", jsonStringArrayProp("Up to 8 short lowercase tags, no '#'."))
                },
            )
            put(
                "required",
                buildJsonArray {
                    add(JsonPrimitive("suggested_title"))
                    add(JsonPrimitive("summary"))
                    add(JsonPrimitive("suggested_tags"))
                },
            )
        }
    }
}
