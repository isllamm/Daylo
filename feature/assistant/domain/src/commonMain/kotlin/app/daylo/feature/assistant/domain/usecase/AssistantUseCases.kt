package app.daylo.feature.assistant.domain.usecase

import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.domain.model.AssistantMessage
import app.daylo.feature.assistant.domain.model.AssistantSendResult
import app.daylo.feature.assistant.domain.model.AssistantStatus
import app.daylo.feature.assistant.domain.model.ProposedAction
import app.daylo.feature.assistant.domain.repository.AssistantGateway
import app.daylo.feature.assistant.domain.repository.AssistantPhotoPicker
import kotlinx.coroutines.flow.Flow

class ObserveAssistantStatusUseCase(private val gateway: AssistantGateway) {
    operator fun invoke(): Flow<AssistantStatus> = gateway.observeStatus()
}

class SendAssistantMessageUseCase(private val gateway: AssistantGateway) {
    suspend operator fun invoke(
        context: AssistantContext,
        history: List<AssistantMessage>,
        userText: String,
        imageJpeg: ByteArray?,
        languageTag: String,
    ): AssistantSendResult = gateway.sendMessage(context, history, userText, imageJpeg, languageTag)
}

class ConfirmAssistantActionUseCase(private val gateway: AssistantGateway) {
    suspend operator fun invoke(action: ProposedAction): Boolean = gateway.executeAction(action)
}

class SwitchAssistantToLiteUseCase(private val gateway: AssistantGateway) {
    suspend operator fun invoke() = gateway.switchToLiteModel()
}

class PickAssistantPhotoUseCase(private val picker: AssistantPhotoPicker) {
    suspend operator fun invoke(fromCamera: Boolean): ByteArray? = picker.pick(fromCamera)
}
