package app.daylo.core.ai

import kotlin.io.encoding.Base64
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class GeminiAiClient(
    private val configRepository: AiConfigRepository,
    private val keyStorage: AiKeyStorage,
    private val transport: AiHttpTransport,
) : AiClient {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun generate(request: AiRequest): AiResult<AiResponse> {
        val current = configRepository.config.first()
        if (!current.enabled) return AiResult.Failure(AiError.Disabled)
        val key = keyStorage.readKey()?.filterNot { it.isWhitespace() }?.takeIf { it.isNotEmpty() }
            ?: return AiResult.Failure(AiError.MissingApiKey)
        return execute(apiKey = key, request = request)
    }

    override suspend fun testConnection(): AiResult<Unit> {
        val current = configRepository.config.first()
        val key = keyStorage.readKey()?.filterNot { it.isWhitespace() }?.takeIf { it.isNotEmpty() }
            ?: return AiResult.Failure(AiError.MissingApiKey)
        val ping = AiRequest(
            model = current.model,
            systemInstruction = "Reply with a short confirmation.",
            steps = listOf(AiStep.UserInput(listOf(AiContentPart.Text("Reply with OK.")))),
            store = false,
            timeoutMillis = if (current.model == AiModel.Hydrogen) HYDROGEN_TEST_TIMEOUT_MS else LITE_TEST_TIMEOUT_MS,
        )
        return when (val result = execute(apiKey = key, request = ping)) {
            is AiResult.Success -> if (result.value.text.isNotBlank()) AiResult.Success(Unit) else AiResult.Failure(AiError.InvalidResponse)
            is AiResult.Failure -> result
        }
    }

    private suspend fun execute(apiKey: String, request: AiRequest): AiResult<AiResponse> {
        val canFallbackToLite = request.model == AiModel.Hydrogen && request.steps.none { it is AiStep.RawModelStep }
        val firstAttempt = if (canFallbackToLite) {
            request.copy(timeoutMillis = minOf(request.timeoutMillis, HYDROGEN_PRIMARY_TIMEOUT_MS))
        } else {
            request
        }
        val primary = executeSingle(apiKey, firstAttempt)
        if (canFallbackToLite && primary is AiResult.Failure && primary.error.shouldFallbackToLite()) {
            val fallback = request.copy(
                model = AiModel.Lite,
                timeoutMillis = maxOf(request.timeoutMillis, FALLBACK_LITE_TIMEOUT_MS),
            )
            return executeSingle(apiKey, fallback)
        }
        return primary
    }

    private suspend fun executeSingle(apiKey: String, request: AiRequest): AiResult<AiResponse> {
        val payload = buildPayload(request).toString()
        val headers = mapOf(
            HEADER_API_KEY to apiKey,
            HEADER_CONTENT_TYPE to CONTENT_TYPE_JSON,
            HEADER_ACCEPT to CONTENT_TYPE_JSON,
            HEADER_API_REVISION to API_REVISION,
        )
        return when (val outcome = transport.postJson(INTERACTIONS_ENDPOINT, headers, payload, request.timeoutMillis)) {
            is AiHttpOutcome.NetworkFailure -> {
                if (outcome.isTimeout) AiResult.Failure(AiError.Timeout) else AiResult.Failure(AiError.Offline)
            }
            is AiHttpOutcome.Response -> parseHttpResponse(outcome, request.model)
        }
    }

    private fun AiError.shouldFallbackToLite(): Boolean =
        this is AiError.Timeout || this is AiError.ServerError

    private fun buildPayload(request: AiRequest): JsonObject = buildJsonObject {
        put("model", request.model.apiId)
        put("store", request.store)
        if (request.systemInstruction.isNotBlank()) {
            put("system_instruction", request.systemInstruction)
        }
        put(
            "generation_config",
            buildJsonObject {
                val thinkingLevel = when (request.model) {
                    AiModel.Hydrogen -> "low"
                    AiModel.Lite -> "minimal"
                }
                put("thinking_level", thinkingLevel)
            },
        )
        put(
            "input",
            buildJsonArray {
                request.steps.forEach { step ->
                    when (step) {
                        is AiStep.UserInput -> add(
                            buildJsonObject {
                                put("type", "user_input")
                                put(
                                    "content",
                                    buildJsonArray {
                                        step.parts.forEach { part -> add(part.toJson()) }
                                    },
                                )
                            },
                        )
                        is AiStep.RawModelStep -> add(step.json)
                        is AiStep.FunctionResult -> add(
                            buildJsonObject {
                                put("type", "function_result")
                                put("call_id", step.callId)
                                put("name", step.name)
                                put(
                                    "result",
                                    buildJsonArray {
                                        add(
                                            buildJsonObject {
                                                put("type", "text")
                                                put("text", step.resultJson)
                                            },
                                        )
                                    },
                                )
                            },
                        )
                    }
                }
            },
        )
        if (request.tools.isNotEmpty()) {
            put(
                "tools",
                buildJsonArray {
                    request.tools.forEach { tool ->
                        add(
                            buildJsonObject {
                                put("type", "function")
                                put("name", tool.name)
                                put("description", tool.description)
                                put("parameters", tool.parameters)
                            },
                        )
                    }
                },
            )
        }
        request.responseJsonSchema?.let { schema ->
            put(
                "response_format",
                buildJsonObject {
                    put("type", "text")
                    put("mime_type", CONTENT_TYPE_JSON)
                    put("schema", schema)
                },
            )
        }
    }

    private fun AiContentPart.toJson(): JsonObject = when (this) {
        is AiContentPart.Text -> buildJsonObject {
            put("type", "text")
            put("text", text)
        }
        is AiContentPart.JpegImage -> buildJsonObject {
            put("type", "image")
            put("mime_type", mimeType)
            put("data", Base64.encode(bytes))
        }
    }

    private fun parseHttpResponse(response: AiHttpOutcome.Response, model: AiModel): AiResult<AiResponse> {
        val code = response.statusCode
        if (code !in 200..299) {
            return AiResult.Failure(mapHttpError(code, response.body, response.retryAfterSeconds))
        }
        val root = runCatching { json.parseToJsonElement(response.body).jsonObject }.getOrNull()
            ?: return AiResult.Failure(AiError.InvalidResponse)

        val status = root["status"]?.jsonPrimitive?.content
        if (status == "failed" || status == "cancelled") {
            val errorText = root["error"]?.toString().orEmpty()
            return if ("safety" in errorText.lowercase() || "block" in errorText.lowercase()) {
                AiResult.Failure(AiError.BlockedBySafety)
            } else {
                AiResult.Failure(AiError.ServerError(code))
            }
        }

        val steps = root["steps"] as? JsonArray ?: JsonArray(emptyList())
        val rawModelSteps = mutableListOf<JsonObject>()
        val toolCalls = mutableListOf<AiToolCall>()
        val textOutput = StringBuilder()

        for (element in steps) {
            val stepObj = element as? JsonObject ?: continue
            val type = (stepObj["type"] as? JsonPrimitive)?.content ?: continue
            if (type != "user_input") {
                rawModelSteps += stepObj
            }
            when (type) {
                "model_output" -> {
                    val content = stepObj["content"] as? JsonArray ?: continue
                    for (item in content) {
                        val itemObj = item as? JsonObject ?: continue
                        val itemType = (itemObj["type"] as? JsonPrimitive)?.content
                        if (itemType == "text") {
                            val text = (itemObj["text"] as? JsonPrimitive)?.content
                            if (text != null) textOutput.append(text)
                        }
                    }
                }
                "function_call" -> {
                    val callId = (stepObj["id"] as? JsonPrimitive)?.content
                        ?: (stepObj["call_id"] as? JsonPrimitive)?.content
                        ?: ""
                    val name = (stepObj["name"] as? JsonPrimitive)?.content ?: continue
                    val arguments = stepObj["arguments"] as? JsonObject ?: JsonObject(emptyMap())
                    toolCalls += AiToolCall(id = callId, name = name, arguments = arguments)
                }
            }
        }

        if (textOutput.isEmpty() && toolCalls.isEmpty()) {
            val fallback = (root["output_text"] as? JsonPrimitive)?.content
            if (!fallback.isNullOrBlank()) {
                textOutput.append(fallback)
            }
        }

        return AiResult.Success(
            AiResponse(
                text = textOutput.toString(),
                toolCalls = toolCalls,
                rawModelSteps = rawModelSteps,
                interactionId = (root["id"] as? JsonPrimitive)?.content,
                model = model,
            ),
        )
    }

    private fun mapHttpError(code: Int, body: String, retryAfterSeconds: Int?): AiError {
        val message = extractErrorMessage(body)
        val lowered = message.orEmpty().lowercase()
        return when {
            code == 401 || code == 403 -> AiError.InvalidApiKey
            code == 429 -> AiError.RateLimited(retryAfterSeconds)
            "api key" in lowered && ("invalid" in lowered || "expired" in lowered) -> AiError.InvalidApiKey
            "safety" in lowered || "blocked" in lowered -> AiError.BlockedBySafety
            code == 400 -> AiError.BadRequest(message)
            code in 500..599 -> AiError.ServerError(code)
            else -> AiError.Unknown(message ?: "HTTP $code")
        }
    }

    private fun extractErrorMessage(body: String): String? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        val err = obj["error"]
        when (err) {
            is JsonObject -> (err["message"] as? JsonPrimitive)?.content
            is JsonPrimitive -> err.content
            else -> (obj["message"] as? JsonPrimitive)?.content
        }
    }.getOrNull()

    companion object {
        const val INTERACTIONS_ENDPOINT = "https://generativelanguage.googleapis.com/v1/interactions"
        const val API_REVISION = "2026-05-20"
        private const val HYDROGEN_PRIMARY_TIMEOUT_MS = 25_000L
        private const val HYDROGEN_TEST_TIMEOUT_MS = 15_000L
        private const val LITE_TEST_TIMEOUT_MS = 30_000L
        private const val FALLBACK_LITE_TIMEOUT_MS = 30_000L
        private const val HEADER_API_KEY = "x-goog-api-key"
        private const val HEADER_CONTENT_TYPE = "Content-Type"
        private const val HEADER_ACCEPT = "Accept"
        private const val HEADER_API_REVISION = "Api-Revision"
        private const val CONTENT_TYPE_JSON = "application/json"
    }
}
