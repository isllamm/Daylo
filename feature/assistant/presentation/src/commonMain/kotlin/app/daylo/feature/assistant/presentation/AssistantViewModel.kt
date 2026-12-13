package app.daylo.feature.assistant.presentation

import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.assistant.domain.model.ActionStatus
import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.domain.model.AssistantMessage
import app.daylo.feature.assistant.domain.model.AssistantSendResult
import app.daylo.feature.assistant.domain.usecase.ConfirmAssistantActionUseCase
import app.daylo.feature.assistant.domain.usecase.ObserveAssistantStatusUseCase
import app.daylo.feature.assistant.domain.usecase.PickAssistantPhotoUseCase
import app.daylo.feature.assistant.domain.usecase.SendAssistantMessageUseCase
import app.daylo.feature.assistant.domain.usecase.SwitchAssistantToLiteUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class AssistantStore(
    context: AssistantContext,
    private val observeStatus: ObserveAssistantStatusUseCase,
    private val sendMessage: SendAssistantMessageUseCase,
    private val confirmAction: ConfirmAssistantActionUseCase,
    private val switchToLite: SwitchAssistantToLiteUseCase,
    private val pickPhoto: PickAssistantPhotoUseCase,
) : BaseUdfStore<AssistantState, AssistantIntent, AssistantEffect>(AssistantState(context = context)) {

    private var nextMessageId = 1L

    override fun onStart(scope: CoroutineScope) {
        observeStatus()
            .onEach { status ->
                reduce {
                    copy(
                        statusLoading = false,
                        aiEnabled = status.enabled,
                        hasApiKey = status.hasApiKey,
                        usingLiteModel = status.usingLiteModel,
                    )
                }
            }
            .launchIn(scope)
    }

    override suspend fun handle(intent: AssistantIntent) {
        when (intent) {
            is AssistantIntent.Input -> reduce { copy(input = intent.text) }
            is AssistantIntent.UseStarter -> reduce { copy(input = intent.text, formVersion = formVersion + 1) }
            is AssistantIntent.Send -> send(intent.languageTag)
            is AssistantIntent.PickPhoto -> pickImage(intent.fromCamera)
            AssistantIntent.RemovePhoto -> reduce { copy(pendingImage = null) }
            is AssistantIntent.ConfirmAction -> confirm(intent.messageId)
            is AssistantIntent.CancelAction -> cancel(intent.messageId)
            AssistantIntent.EditMedicineAction -> send(AssistantEffect.OpenMedicineEdit)
            AssistantIntent.EditExpenseAction -> send(AssistantEffect.OpenExpenseEdit)
            AssistantIntent.SwitchToLite -> {
                switchToLite()
                reduce { copy(errorKind = null, rateLimitedRetrySeconds = null) }
                send(AssistantEffect.SwitchedToLite)
            }
            AssistantIntent.OpenAiSettings -> send(AssistantEffect.OpenAiSettings)
            AssistantIntent.ClearError -> reduce { copy(errorKind = null, rateLimitedRetrySeconds = null) }
            AssistantIntent.Back -> send(AssistantEffect.Back)
        }
    }

    private suspend fun send(languageTag: String) {
        val current = state.value
        val trimmed = current.input.trim()
        val image = current.pendingImage
        if (current.sending || (trimmed.isEmpty() && image == null)) return

        val priorHistory = current.messages
        val userMsg = AssistantMessage(
            id = nextMessageId++,
            fromUser = true,
            text = trimmed,
            hasImage = image != null,
        )
        reduce {
            copy(
                messages = messages + userMsg,
                input = "",
                formVersion = formVersion + 1,
                pendingImage = null,
                sending = true,
                errorKind = null,
                rateLimitedRetrySeconds = null,
            )
        }

        val outcome = try {
            sendMessage(current.context, priorHistory, trimmed, image, languageTag)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            reduce { copy(sending = false, errorKind = app.daylo.feature.assistant.domain.model.AssistantErrorKind.Failed) }
            return
        }

        when (outcome) {
            is AssistantSendResult.Success -> {
                val reply = AssistantMessage(
                    id = nextMessageId++,
                    fromUser = false,
                    text = outcome.reply.text,
                    action = outcome.reply.action,
                    actionStatus = ActionStatus.Pending,
                    isMedicalNotice = outcome.reply.medicalNotice,
                )
                reduce { copy(sending = false, messages = messages + reply) }
            }
            is AssistantSendResult.Failure -> {
                reduce {
                    copy(
                        sending = false,
                        errorKind = outcome.kind,
                        rateLimitedRetrySeconds = outcome.retryAfterSeconds,
                    )
                }
            }
        }
    }

    private suspend fun pickImage(fromCamera: Boolean) {
        if (state.value.photoBusy) return
        reduce { copy(photoBusy = true) }
        val bytes = try {
            pickPhoto(fromCamera)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            send(AssistantEffect.PhotoFailed)
            null
        } finally {
            reduce { copy(photoBusy = false) }
        }
        if (bytes != null) reduce { copy(pendingImage = bytes) }
    }

    private suspend fun confirm(messageId: Long) {
        val current = state.value
        if (current.confirmingMessageId != null) return
        val target = current.messages.firstOrNull { it.id == messageId } ?: return
        val action = target.action ?: return
        if (target.actionStatus != ActionStatus.Pending) return

        reduce { copy(confirmingMessageId = messageId) }
        val ok = try {
            confirmAction(action)
        } finally {
            reduce { copy(confirmingMessageId = null) }
        }
        val nextStatus = if (ok) ActionStatus.Confirmed else ActionStatus.Failed
        updateActionStatus(messageId, nextStatus)
        send(if (ok) AssistantEffect.ActionConfirmed else AssistantEffect.ActionFailed)
    }

    private fun cancel(messageId: Long) {
        val target = state.value.messages.firstOrNull { it.id == messageId } ?: return
        if (target.actionStatus != ActionStatus.Pending) return
        updateActionStatus(messageId, ActionStatus.Cancelled)
    }

    private fun updateActionStatus(messageId: Long, status: ActionStatus) {
        reduce {
            copy(
                messages = messages.map { msg ->
                    if (msg.id == messageId) msg.copy(actionStatus = status) else msg
                },
            )
        }
    }
}

class AssistantViewModel(store: AssistantStore) :
    UdfViewModel<AssistantState, AssistantIntent, AssistantEffect>(store)
