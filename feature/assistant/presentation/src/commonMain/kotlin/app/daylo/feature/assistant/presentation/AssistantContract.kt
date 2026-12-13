package app.daylo.feature.assistant.presentation

import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.domain.model.AssistantErrorKind
import app.daylo.feature.assistant.domain.model.AssistantMessage

data class AssistantState(
    val context: AssistantContext,
    val statusLoading: Boolean = true,
    val aiEnabled: Boolean = false,
    val hasApiKey: Boolean = false,
    val usingLiteModel: Boolean = false,
    val messages: List<AssistantMessage> = emptyList(),
    val input: String = "",
    val formVersion: Int = 0,
    val pendingImage: ByteArray? = null,
    val sending: Boolean = false,
    val photoBusy: Boolean = false,
    val confirmingMessageId: Long? = null,
    val rateLimitedRetrySeconds: Int? = null,
    val errorKind: AssistantErrorKind? = null,
) {
    val isReady: Boolean get() = aiEnabled && hasApiKey

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AssistantState) return false
        return context == other.context &&
            statusLoading == other.statusLoading &&
            aiEnabled == other.aiEnabled &&
            hasApiKey == other.hasApiKey &&
            usingLiteModel == other.usingLiteModel &&
            messages == other.messages &&
            input == other.input &&
            formVersion == other.formVersion &&
            ((pendingImage == null && other.pendingImage == null) ||
                (pendingImage != null && other.pendingImage != null && pendingImage.contentEquals(other.pendingImage))) &&
            sending == other.sending &&
            photoBusy == other.photoBusy &&
            confirmingMessageId == other.confirmingMessageId &&
            rateLimitedRetrySeconds == other.rateLimitedRetrySeconds &&
            errorKind == other.errorKind
    }

    override fun hashCode(): Int {
        var result = context.hashCode()
        result = 31 * result + statusLoading.hashCode()
        result = 31 * result + aiEnabled.hashCode()
        result = 31 * result + hasApiKey.hashCode()
        result = 31 * result + usingLiteModel.hashCode()
        result = 31 * result + messages.hashCode()
        result = 31 * result + input.hashCode()
        result = 31 * result + formVersion
        result = 31 * result + (pendingImage?.contentHashCode() ?: 0)
        result = 31 * result + sending.hashCode()
        result = 31 * result + photoBusy.hashCode()
        result = 31 * result + (confirmingMessageId?.hashCode() ?: 0)
        result = 31 * result + (rateLimitedRetrySeconds ?: 0)
        result = 31 * result + (errorKind?.hashCode() ?: 0)
        return result
    }
}

sealed interface AssistantIntent {
    data class Input(val text: String) : AssistantIntent
    data class UseStarter(val text: String) : AssistantIntent
    data class Send(val languageTag: String) : AssistantIntent
    data class PickPhoto(val fromCamera: Boolean) : AssistantIntent
    data object RemovePhoto : AssistantIntent
    data class ConfirmAction(val messageId: Long) : AssistantIntent
    data class CancelAction(val messageId: Long) : AssistantIntent
    data object EditMedicineAction : AssistantIntent
    data object EditExpenseAction : AssistantIntent
    data object SwitchToLite : AssistantIntent
    data object OpenAiSettings : AssistantIntent
    data object ClearError : AssistantIntent
    data object Back : AssistantIntent
}

sealed interface AssistantEffect {
    data object Back : AssistantEffect
    data object OpenAiSettings : AssistantEffect
    data object OpenMedicineEdit : AssistantEffect
    data object OpenExpenseEdit : AssistantEffect
    data object ActionConfirmed : AssistantEffect
    data object ActionFailed : AssistantEffect
    data object PhotoFailed : AssistantEffect
    data object SwitchedToLite : AssistantEffect
}
