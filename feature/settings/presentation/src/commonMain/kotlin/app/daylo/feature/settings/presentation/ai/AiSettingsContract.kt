package app.daylo.feature.settings.presentation.ai

import app.daylo.feature.settings.domain.model.AiModelChoice
import app.daylo.feature.settings.domain.model.AiPrivacyScope
import app.daylo.feature.settings.domain.model.AiTestOutcome

data class AiSettingsState(
    val loading: Boolean = true,
    val enabled: Boolean = false,
    val hasApiKey: Boolean = false,
    val keyHint: String? = null,
    val keyInput: String = "",
    val formVersion: Int = 0,
    val model: AiModelChoice = AiModelChoice.Hydrogen,
    val allowedScopes: Set<AiPrivacyScope> = AiPrivacyScope.entries.toSet(),
    val testing: Boolean = false,
    val lastTestOutcome: AiTestOutcome? = null,
)

sealed interface AiSettingsIntent {
    data class ToggleEnabled(val on: Boolean) : AiSettingsIntent
    data class KeyInput(val text: String) : AiSettingsIntent
    data object SaveKey : AiSettingsIntent
    data object RemoveKey : AiSettingsIntent
    data class SelectModel(val model: AiModelChoice) : AiSettingsIntent
    data class ToggleScope(val scope: AiPrivacyScope, val on: Boolean) : AiSettingsIntent
    data object TestConnection : AiSettingsIntent
    data object Back : AiSettingsIntent
}

sealed interface AiSettingsEffect {
    data object Back : AiSettingsEffect
    data object KeySaved : AiSettingsEffect
    data object KeyRemoved : AiSettingsEffect
    data object KeyEmpty : AiSettingsEffect
    data class TestFinished(val outcome: AiTestOutcome) : AiSettingsEffect
}
