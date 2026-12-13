package app.daylo.feature.settings.presentation.ai

import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.settings.domain.usecase.ClearAiApiKeyUseCase
import app.daylo.feature.settings.domain.usecase.ObserveAiSettingsUseCase
import app.daylo.feature.settings.domain.usecase.SaveAiApiKeyUseCase
import app.daylo.feature.settings.domain.usecase.SetAiEnabledUseCase
import app.daylo.feature.settings.domain.usecase.SetAiModelUseCase
import app.daylo.feature.settings.domain.usecase.SetAiScopeEnabledUseCase
import app.daylo.feature.settings.domain.usecase.TestAiConnectionUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class AiSettingsStore(
    private val observeAiSettings: ObserveAiSettingsUseCase,
    private val setAiEnabled: SetAiEnabledUseCase,
    private val saveAiApiKey: SaveAiApiKeyUseCase,
    private val clearAiApiKey: ClearAiApiKeyUseCase,
    private val setAiModel: SetAiModelUseCase,
    private val setAiScopeEnabled: SetAiScopeEnabledUseCase,
    private val testAiConnection: TestAiConnectionUseCase,
) : BaseUdfStore<AiSettingsState, AiSettingsIntent, AiSettingsEffect>(AiSettingsState()) {

    override fun onStart(scope: CoroutineScope) {
        scope.launch {
            observeAiSettings().collect { snapshot ->
                reduce {
                    copy(
                        loading = false,
                        enabled = snapshot.enabled,
                        hasApiKey = snapshot.hasApiKey,
                        keyHint = snapshot.keyHint,
                        model = snapshot.model,
                        allowedScopes = snapshot.allowedScopes,
                    )
                }
            }
        }
    }

    override suspend fun handle(intent: AiSettingsIntent) {
        when (intent) {
            is AiSettingsIntent.ToggleEnabled -> {
                if (intent.on && !state.value.hasApiKey) {
                    send(AiSettingsEffect.KeyEmpty)
                } else {
                    setAiEnabled(intent.on)
                }
            }
            is AiSettingsIntent.KeyInput -> reduce { copy(keyInput = intent.text) }
            AiSettingsIntent.SaveKey -> saveKey()
            AiSettingsIntent.RemoveKey -> {
                clearAiApiKey()
                reduce { copy(keyInput = "", formVersion = formVersion + 1, lastTestOutcome = null) }
                send(AiSettingsEffect.KeyRemoved)
            }
            is AiSettingsIntent.SelectModel -> setAiModel(intent.model)
            is AiSettingsIntent.ToggleScope -> setAiScopeEnabled(intent.scope, intent.on)
            AiSettingsIntent.TestConnection -> runTestConnection()
            AiSettingsIntent.Back -> send(AiSettingsEffect.Back)
        }
    }

    private suspend fun saveKey() {
        val raw = state.value.keyInput.filterNot { it.isWhitespace() }
        if (raw.isEmpty()) {
            send(AiSettingsEffect.KeyEmpty)
            return
        }
        saveAiApiKey(raw)
        if (!state.value.enabled) {
            setAiEnabled(true)
        }
        reduce { copy(keyInput = "", formVersion = formVersion + 1, lastTestOutcome = null) }
        send(AiSettingsEffect.KeySaved)
    }

    private suspend fun runTestConnection() {
        if (state.value.testing) return
        reduce { copy(testing = true) }
        val outcome = try {
            testAiConnection()
        } finally {
            reduce { copy(testing = false) }
        }
        reduce { copy(lastTestOutcome = outcome) }
        send(AiSettingsEffect.TestFinished(outcome))
    }
}

class AiSettingsViewModel(store: AiSettingsStore) :
    UdfViewModel<AiSettingsState, AiSettingsIntent, AiSettingsEffect>(store)
