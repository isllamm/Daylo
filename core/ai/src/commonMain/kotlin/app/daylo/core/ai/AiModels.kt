package app.daylo.core.ai

import kotlinx.serialization.json.JsonObject

/** Supported Gemini API models for Daylo's BYOK assistant. */
enum class AiModel(val apiId: String) {
    Lite("gemini-3.5-flash-lite"),
    Hydrogen("gemini-4-hydrogen"),
}

/** Per-area privacy toggles controlling what local data the Assistant may read via tools. */
enum class AiScope {
    Medicine,
    Water,
    Workout,
    Expenses,
    Bills,
    Savings,
    Reading,
    Notes,
}

data class AiConfig(
    val enabled: Boolean = false,
    val hasApiKey: Boolean = false,
    val keyHint: String? = null,
    val model: AiModel = AiModel.Lite,
    val allowedScopes: Set<AiScope> = AiScope.entries.toSet(),
)

/** Masks a user API key for UI display without exposing the full secret. */
fun maskApiKey(raw: String): String {
    val trimmed = raw.filterNot { it.isWhitespace() }
    if (trimmed.isEmpty()) return ""
    return if (trimmed.length <= 8) "••••" else "${trimmed.take(4)}…${trimmed.takeLast(4)}"
}

sealed interface AiContentPart {
    data class Text(val text: String) : AiContentPart

    data class JpegImage(
        val bytes: ByteArray,
        val mimeType: String = "image/jpeg",
    ) : AiContentPart {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is JpegImage) return false
            return mimeType == other.mimeType && bytes.contentEquals(other.bytes)
        }

        override fun hashCode(): Int = 31 * mimeType.hashCode() + bytes.contentHashCode()
    }
}

sealed interface AiStep {
    data class UserInput(val parts: List<AiContentPart>) : AiStep

    /** Model-returned step replayed verbatim (including thoughts + signatures) when store = false. */
    data class RawModelStep(val json: JsonObject) : AiStep

    data class FunctionResult(
        val callId: String,
        val name: String,
        val resultJson: String,
    ) : AiStep
}

data class AiToolDeclaration(
    val name: String,
    val description: String,
    val parameters: JsonObject,
)

data class AiToolCall(
    val id: String,
    val name: String,
    val arguments: JsonObject,
)

data class AiRequest(
    val model: AiModel,
    val systemInstruction: String,
    val steps: List<AiStep>,
    val tools: List<AiToolDeclaration> = emptyList(),
    val responseJsonSchema: JsonObject? = null,
    val store: Boolean = false,
    val timeoutMillis: Long = 60_000L,
)

data class AiResponse(
    val text: String,
    val toolCalls: List<AiToolCall>,
    val rawModelSteps: List<JsonObject>,
    val interactionId: String? = null,
    val model: AiModel? = null,
)

sealed interface AiError {
    data object Disabled : AiError
    data object MissingApiKey : AiError
    data object Offline : AiError
    data object InvalidApiKey : AiError
    data class RateLimited(val retryAfterSeconds: Int? = null) : AiError
    data object BlockedBySafety : AiError
    data class BadRequest(val detail: String? = null) : AiError
    data object Timeout : AiError
    data class ServerError(val code: Int) : AiError
    data object InvalidResponse : AiError
    data class Unknown(val detail: String? = null) : AiError
}

sealed interface AiResult<out T> {
    data class Success<T>(val value: T) : AiResult<T>
    data class Failure(val error: AiError) : AiResult<Nothing>
}
