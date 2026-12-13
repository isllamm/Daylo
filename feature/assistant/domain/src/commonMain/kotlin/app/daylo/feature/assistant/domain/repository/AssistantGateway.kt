package app.daylo.feature.assistant.domain.repository

import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.domain.model.AssistantMessage
import app.daylo.feature.assistant.domain.model.AssistantSendResult
import app.daylo.feature.assistant.domain.model.AssistantStatus
import app.daylo.feature.assistant.domain.model.ProposedAction
import kotlinx.coroutines.flow.Flow

interface AssistantGateway {
    fun observeStatus(): Flow<AssistantStatus>

    suspend fun switchToLiteModel()

    suspend fun sendMessage(
        context: AssistantContext,
        history: List<AssistantMessage>,
        userText: String,
        imageJpeg: ByteArray?,
        languageTag: String,
    ): AssistantSendResult

    suspend fun executeAction(action: ProposedAction): Boolean
}

interface AssistantPhotoPicker {
    suspend fun pick(fromCamera: Boolean): ByteArray?
}
