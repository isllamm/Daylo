package app.daylo.core.common.settings

import kotlinx.coroutines.flow.Flow

/** [tag] is null when the app follows the phone's language. */
enum class AppLanguage(val tag: String?) {
    System(null),
    English("en"),
    Arabic("ar"),
}

enum class AppTheme { System, Light, Dark }

data class AppSettings(
    val language: AppLanguage = AppLanguage.System,
    val theme: AppTheme = AppTheme.System,
)

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setTheme(theme: AppTheme)
}
