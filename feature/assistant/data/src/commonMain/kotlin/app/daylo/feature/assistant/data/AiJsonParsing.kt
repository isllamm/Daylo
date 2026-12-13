package app.daylo.feature.assistant.data

import app.daylo.core.ai.AiError
import app.daylo.feature.assistant.domain.model.AssistantErrorKind
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

internal val AssistantJson = Json { ignoreUnknownKeys = true }

internal fun JsonObject.str(key: String): String =
    (this[key] as? JsonPrimitive)?.takeIf { it.isString || it.content != "null" }?.content.orEmpty()

internal fun JsonObject.intOrNull(key: String): Int? =
    (this[key] as? JsonPrimitive)?.intOrNull

internal fun JsonObject.longOrNull(key: String): Long? =
    (this[key] as? JsonPrimitive)?.longOrNull

internal fun JsonObject.boolOrNull(key: String): Boolean? =
    (this[key] as? JsonPrimitive)?.booleanOrNull

internal fun JsonObject.strArray(key: String): List<String> =
    (this[key] as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.content?.trim()?.takeIf(String::isNotEmpty) }
        .orEmpty()

internal fun parseJsonObject(raw: String): JsonObject? {
    val cleaned = raw.trim()
        .removePrefix("```json")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
    return runCatching { AssistantJson.parseToJsonElement(cleaned) as? JsonObject }.getOrNull()
}

internal fun parseLocalDateIso(raw: String?): LocalDate? {
    val cleaned = raw?.trim()?.takeIf { it.length >= 10 } ?: return null
    return runCatching { LocalDate.parse(cleaned.substring(0, 10)) }.getOrNull()
}

internal fun parseLocalTime24(raw: String?): LocalTime? {
    val cleaned = raw?.trim() ?: return null
    val parts = cleaned.split(':')
    if (parts.size < 2) return null
    val hour = parts[0].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
    val minute = parts[1].take(2).toIntOrNull()?.takeIf { it in 0..59 } ?: return null
    return LocalTime(hour, minute)
}

internal fun parseDaysOfWeek(items: List<String>): Set<DayOfWeek> {
    if (items.isEmpty()) return DayOfWeek.entries.toSet()
    val parsed = items.mapNotNullTo(mutableSetOf()) { token ->
        when (token.trim().lowercase()) {
            "mon", "monday" -> DayOfWeek.MONDAY
            "tue", "tues", "tuesday" -> DayOfWeek.TUESDAY
            "wed", "wednesday" -> DayOfWeek.WEDNESDAY
            "thu", "thur", "thursday" -> DayOfWeek.THURSDAY
            "fri", "friday" -> DayOfWeek.FRIDAY
            "sat", "saturday" -> DayOfWeek.SATURDAY
            "sun", "sunday" -> DayOfWeek.SUNDAY
            else -> null
        }
    }
    return parsed.ifEmpty { DayOfWeek.entries.toSet() }
}

internal fun jsonStringProp(description: String): JsonObject = buildJsonObject {
    put("type", "string")
    put("description", description)
}

internal fun jsonIntOrNullProp(description: String): JsonObject = buildJsonObject {
    put("type", kotlinx.serialization.json.buildJsonArray {
        add(JsonPrimitive("integer"))
        add(JsonPrimitive("null"))
    })
    put("description", description)
}

internal fun jsonBoolProp(description: String): JsonObject = buildJsonObject {
    put("type", "boolean")
    put("description", description)
}

internal fun jsonStringArrayProp(description: String): JsonObject = buildJsonObject {
    put("type", "array")
    put("items", buildJsonObject { put("type", "string") })
    put("description", description)
}

internal fun AiError.toAssistantErrorKind(): AssistantErrorKind = when (this) {
    AiError.Disabled -> AssistantErrorKind.Disabled
    AiError.MissingApiKey -> AssistantErrorKind.MissingKey
    AiError.InvalidApiKey -> AssistantErrorKind.InvalidKey
    is AiError.RateLimited -> AssistantErrorKind.RateLimited
    AiError.Offline -> AssistantErrorKind.Offline
    AiError.Timeout -> AssistantErrorKind.Timeout
    AiError.BlockedBySafety -> AssistantErrorKind.Safety
    is AiError.BadRequest,
    is AiError.ServerError,
    AiError.InvalidResponse,
    is AiError.Unknown,
    -> AssistantErrorKind.Failed
}
