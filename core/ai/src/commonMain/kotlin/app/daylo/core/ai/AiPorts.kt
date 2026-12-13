package app.daylo.core.ai

import kotlinx.coroutines.flow.Flow

/** Optional build-time default Gemini API key injected on app startup. */
data class DefaultAiApiKey(val value: String? = null)

interface AiClient {
    suspend fun generate(request: AiRequest): AiResult<AiResponse>
    suspend fun testConnection(): AiResult<Unit>
}

interface AiKeyStorage {
    suspend fun readKey(): String?
    suspend fun writeKey(key: String)
    suspend fun clearKey()
}

interface AiConfigRepository {
    val config: Flow<AiConfig>
    suspend fun setEnabled(enabled: Boolean)
    suspend fun saveApiKey(rawKey: String)
    suspend fun clearApiKey()
    suspend fun setModel(model: AiModel)
    suspend fun setScopeEnabled(scope: AiScope, enabled: Boolean)
}

interface AiHttpTransport {
    suspend fun postJson(
        url: String,
        headers: Map<String, String>,
        body: String,
        timeoutMillis: Long,
    ): AiHttpOutcome
}

sealed interface AiHttpOutcome {
    data class Response(
        val statusCode: Int,
        val body: String,
        val retryAfterSeconds: Int? = null,
    ) : AiHttpOutcome

    data class NetworkFailure(
        val isTimeout: Boolean,
        val detail: String? = null,
    ) : AiHttpOutcome
}
