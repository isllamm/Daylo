package app.daylo.feature.assistant.data

import app.daylo.core.ai.AiClient
import app.daylo.core.ai.AiConfig
import app.daylo.core.ai.AiConfigRepository
import app.daylo.core.ai.AiError
import app.daylo.core.ai.AiModel
import app.daylo.core.ai.AiRequest
import app.daylo.core.ai.AiResponse
import app.daylo.core.ai.AiResult
import app.daylo.core.ai.AiScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class FakeAiConfigRepository(
    initial: AiConfig = AiConfig(enabled = true, hasApiKey = true, keyHint = "AIza…1234"),
) : AiConfigRepository {
    private val state = MutableStateFlow(initial)
    override val config: Flow<AiConfig> = state

    override suspend fun setEnabled(enabled: Boolean) {
        state.update { it.copy(enabled = enabled) }
    }

    override suspend fun saveApiKey(rawKey: String) {
        state.update { it.copy(hasApiKey = rawKey.isNotBlank(), keyHint = "AIza…test") }
    }

    override suspend fun clearApiKey() {
        state.update { it.copy(enabled = false, hasApiKey = false, keyHint = null) }
    }

    override suspend fun setModel(model: AiModel) {
        state.update { it.copy(model = model) }
    }

    override suspend fun setScopeEnabled(scope: AiScope, enabled: Boolean) {
        state.update { current ->
            val next = if (enabled) current.allowedScopes + scope else current.allowedScopes - scope
            current.copy(allowedScopes = next)
        }
    }
}

internal class RecordingAiClient(
    var nextResult: AiResult<AiResponse> = AiResult.Failure(AiError.InvalidResponse),
) : AiClient {
    val recorded = mutableListOf<AiRequest>()
    val queuedResults = ArrayDeque<AiResult<AiResponse>>()

    override suspend fun generate(request: AiRequest): AiResult<AiResponse> {
        recorded += request
        return if (queuedResults.isNotEmpty()) queuedResults.removeFirst() else nextResult
    }

    override suspend fun testConnection(): AiResult<Unit> = AiResult.Success(Unit)
}
