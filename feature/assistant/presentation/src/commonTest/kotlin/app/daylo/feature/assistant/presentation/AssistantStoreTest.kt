package app.daylo.feature.assistant.presentation

import app.cash.turbine.test
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.assistant.domain.model.ActionStatus
import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.domain.model.AssistantErrorKind
import app.daylo.feature.assistant.domain.model.AssistantMessage
import app.daylo.feature.assistant.domain.model.AssistantReply
import app.daylo.feature.assistant.domain.model.AssistantSendResult
import app.daylo.feature.assistant.domain.model.AssistantStatus
import app.daylo.feature.assistant.domain.model.ProposedAction
import app.daylo.feature.assistant.domain.repository.AssistantGateway
import app.daylo.feature.assistant.domain.repository.AssistantPhotoPicker
import app.daylo.feature.assistant.domain.usecase.ConfirmAssistantActionUseCase
import app.daylo.feature.assistant.domain.usecase.ObserveAssistantStatusUseCase
import app.daylo.feature.assistant.domain.usecase.PickAssistantPhotoUseCase
import app.daylo.feature.assistant.domain.usecase.SendAssistantMessageUseCase
import app.daylo.feature.assistant.domain.usecase.SwitchAssistantToLiteUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class AssistantStoreTest {
    private val gateway = FakeAssistantGateway()
    private val picker = FakePhotoPicker()

    private fun createStore(scope: CoroutineScope, context: AssistantContext = AssistantContext.Today) = AssistantStore(
        context = context,
        observeStatus = ObserveAssistantStatusUseCase(gateway),
        sendMessage = SendAssistantMessageUseCase(gateway),
        confirmAction = ConfirmAssistantActionUseCase(gateway),
        switchToLite = SwitchAssistantToLiteUseCase(gateway),
        pickPhoto = PickAssistantPhotoUseCase(picker),
    ).apply { attach(scope) }

    @Test
    fun confirmingActionExecutesOnceAndCancellingNeverWrites() = runStoreTest {
        gateway.nextSend = AssistantSendResult.Success(
            AssistantReply(
                text = "Add 250 ml of water?",
                action = ProposedAction.AddWater(250),
            ),
        )
        val store = createStore(backgroundScope)
        store.onIntent(AssistantIntent.Input("Add 250 ml water"))
        store.onIntent(AssistantIntent.Send("en"))

        val actionMsgId = store.state.value.messages.last().id
        assertEquals(ActionStatus.Pending, store.state.value.messages.last().actionStatus)

        store.effects.test {
            store.onIntent(AssistantIntent.ConfirmAction(actionMsgId))
            assertEquals(AssistantEffect.ActionConfirmed, awaitItem())
        }
        assertEquals(1, gateway.executed.size)
        assertEquals(ActionStatus.Confirmed, store.state.value.messages.last().actionStatus)

        // Repeating confirm or cancel after confirmation must not mutate again.
        store.onIntent(AssistantIntent.ConfirmAction(actionMsgId))
        store.onIntent(AssistantIntent.CancelAction(actionMsgId))
        assertEquals(1, gateway.executed.size)
        assertEquals(ActionStatus.Confirmed, store.state.value.messages.last().actionStatus)

        // Second card: cancel writes nothing.
        store.onIntent(AssistantIntent.Input("Another 250 ml"))
        store.onIntent(AssistantIntent.Send("en"))
        val secondId = store.state.value.messages.last().id
        store.onIntent(AssistantIntent.CancelAction(secondId))
        assertEquals(1, gateway.executed.size)
        assertEquals(ActionStatus.Cancelled, store.state.value.messages.last().actionStatus)
    }

    @Test
    fun rateLimitAllowsOneTapSwitchToFlashLite() = runStoreTest {
        gateway.nextSend = AssistantSendResult.Failure(AssistantErrorKind.RateLimited, retryAfterSeconds = 20)
        val store = createStore(backgroundScope)
        store.onIntent(AssistantIntent.Input("Hello"))
        store.onIntent(AssistantIntent.Send("en"))

        assertEquals(AssistantErrorKind.RateLimited, store.state.value.errorKind)
        assertEquals(20, store.state.value.rateLimitedRetrySeconds)

        store.effects.test {
            store.onIntent(AssistantIntent.SwitchToLite)
            assertEquals(AssistantEffect.SwitchedToLite, awaitItem())
        }
        assertTrue(store.state.value.usingLiteModel)
        assertNull(store.state.value.errorKind)
    }

    @Test
    fun disabledAssistantOpensSettingsWhenRequested() = runStoreTest {
        gateway.status.value = AssistantStatus(enabled = false, hasApiKey = false, usingLiteModel = false)
        val store = createStore(backgroundScope)
        assertEquals(false, store.state.value.isReady)
        store.effects.test {
            store.onIntent(AssistantIntent.OpenAiSettings)
            assertEquals(AssistantEffect.OpenAiSettings, awaitItem())
        }
    }

    private class FakeAssistantGateway : AssistantGateway {
        val status = MutableStateFlow(AssistantStatus(enabled = true, hasApiKey = true, usingLiteModel = false))
        var nextSend: AssistantSendResult = AssistantSendResult.Success(AssistantReply("OK"))
        val executed = mutableListOf<ProposedAction>()

        override fun observeStatus(): Flow<AssistantStatus> = status
        override suspend fun switchToLiteModel() {
            status.update { it.copy(usingLiteModel = true) }
        }
        override suspend fun sendMessage(
            context: AssistantContext,
            history: List<AssistantMessage>,
            userText: String,
            imageJpeg: ByteArray?,
            languageTag: String,
        ): AssistantSendResult = nextSend
        override suspend fun executeAction(action: ProposedAction): Boolean {
            executed += action
            return true
        }
    }

    private class FakePhotoPicker : AssistantPhotoPicker {
        override suspend fun pick(fromCamera: Boolean): ByteArray? = null
    }
}
