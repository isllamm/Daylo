package app.daylo.feature.settings

import app.daylo.core.common.settings.AppLanguage
import app.daylo.core.common.settings.AppTheme

data class SettingsState(
    val language: AppLanguage = AppLanguage.System,
    val theme: AppTheme = AppTheme.System,
)

sealed interface SettingsIntent {
    data class ChangeLanguage(val language: AppLanguage) : SettingsIntent
    data class ChangeTheme(val theme: AppTheme) : SettingsIntent
    data object OpenGallery : SettingsIntent
    data object Back : SettingsIntent
}

sealed interface SettingsEffect {
    data object OpenGallery : SettingsEffect
    data object Back : SettingsEffect
}
