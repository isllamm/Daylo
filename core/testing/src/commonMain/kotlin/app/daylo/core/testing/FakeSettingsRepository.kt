package app.daylo.core.testing

import app.daylo.core.common.settings.AppLanguage
import app.daylo.core.common.settings.AppSettings
import app.daylo.core.common.settings.AppTheme
import app.daylo.core.common.settings.HomeModule
import app.daylo.core.common.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class FakeSettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: StateFlow<AppSettings> = state

    override suspend fun setLanguage(language: AppLanguage) {
        state.update { it.copy(language = language) }
    }

    override suspend fun setTheme(theme: AppTheme) {
        state.update { it.copy(theme = theme) }
    }

    override suspend fun setModuleHidden(module: HomeModule, hidden: Boolean) {
        state.update { current ->
            val updated = if (hidden) current.hiddenModules + module else current.hiddenModules - module
            current.copy(hiddenModules = updated)
        }
    }
}
