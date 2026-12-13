package app.daylo.feature.settings.presentation.ai

import app.cash.turbine.test
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.settings.domain.model.AiModelChoice
import app.daylo.feature.settings.domain.model.AiPrivacyScope
import app.daylo.feature.settings.domain.model.AiTestOutcome
import app.daylo.feature.settings.domain.usecase.ClearAiApiKeyUseCase
import app.daylo.feature.settings.domain.usecase.ObserveAiSettingsUseCase
import app.daylo.feature.settings.domain.usecase.SaveAiApiKeyUseCase
import app.daylo.feature.settings.domain.usecase.SetAiEnabledUseCase
import app.daylo.feature.settings.domain.usecase.SetAiModelUseCase
import app.daylo.feature.settings.domain.usecase.SetAiScopeEnabledUseCase
import app.daylo.feature.settings.domain.usecase.TestAiConnectionUseCase
import app.daylo.feature.settings.presentation.FakeAiSettingsGateway
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AiSettingsStoreTest {
    private val gateway = FakeAiSettingsGateway()

    private fun createStore() = AiSettingsStore(
        observeAiSettings = ObserveAiSettingsUseCase(gateway),
        setAiEnabled = SetAiEnabledUseCase(gateway),
        saveAiApiKey = SaveAiApiKeyUseCase(gateway),
        clearAiApiKey = ClearAiApiKeyUseCase(gateway),
        setAiModel = SetAiModelUseCase(gateway),
        setAiScopeEnabled = SetAiScopeEnabledUseCase(gateway),
        testAiConnection = TestAiConnectionUseCase(gateway),
    )

    @Test
    fun cannotEnableWithoutKeyAndSavingKeyEnablesAndClearsInput() = runStoreTest {
        val store = createStore().apply { attach(backgroundScope) }
        store.effects.test {
            store.onIntent(AiSettingsIntent.ToggleEnabled(true))
            assertEquals(AiSettingsEffect.KeyEmpty, awaitItem())
            assertFalse(store.state.value.enabled)

            store.onIntent(AiSettingsIntent.KeyInput("  AIzaSecretKey1234  "))
            store.onIntent(AiSettingsIntent.SaveKey)
            assertEquals(AiSettingsEffect.KeySaved, awaitItem())
        }
        assertTrue(store.state.value.hasApiKey)
        assertTrue(store.state.value.enabled)
        assertEquals("AIza…1234", store.state.value.keyHint)
        assertEquals("", store.state.value.keyInput)

        store.effects.test {
            store.onIntent(AiSettingsIntent.RemoveKey)
            assertEquals(AiSettingsEffect.KeyRemoved, awaitItem())
        }
        assertFalse(store.state.value.hasApiKey)
        assertFalse(store.state.value.enabled)
        assertNull(store.state.value.keyHint)
    }

    @Test
    fun changesModelScopesAndTestsConnection() = runStoreTest {
        val store = createStore().apply { attach(backgroundScope) }
        assertEquals(AiModelChoice.Lite, store.state.value.model)

        store.onIntent(AiSettingsIntent.SelectModel(AiModelChoice.Hydrogen))
        assertEquals(AiModelChoice.Hydrogen, store.state.value.model)

        store.onIntent(AiSettingsIntent.ToggleScope(AiPrivacyScope.Notes, false))
        assertFalse(AiPrivacyScope.Notes in store.state.value.allowedScopes)

        gateway.nextTestOutcome = AiTestOutcome.TimedOut
        store.effects.test {
            store.onIntent(AiSettingsIntent.TestConnection)
            assertEquals(AiSettingsEffect.TestFinished(AiTestOutcome.TimedOut), awaitItem())
        }
        assertEquals(AiTestOutcome.TimedOut, store.state.value.lastTestOutcome)
        assertFalse(store.state.value.testing)

        gateway.nextTestOutcome = AiTestOutcome.Connected
        store.effects.test {
            store.onIntent(AiSettingsIntent.TestConnection)
            assertEquals(AiSettingsEffect.TestFinished(AiTestOutcome.Connected), awaitItem())
        }
        assertEquals(AiTestOutcome.Connected, store.state.value.lastTestOutcome)
        assertFalse(store.state.value.testing)
    }
}
