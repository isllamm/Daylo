package app.daylo.core.common.settings

import kotlinx.coroutines.flow.Flow

/** [tag] is null when the app follows the phone's language. */
enum class AppLanguage(val tag: String?) {
    System(null),
    English("en"),
    Arabic("ar"),
}

enum class AppTheme { System, Light, Dark }

/** Optional home modules the user can show or hide on the Now screen for progressive disclosure. */
enum class HomeModule { Medicine, Water, Reading, Bills }

data class AppSettings(
    val language: AppLanguage = AppLanguage.System,
    val theme: AppTheme = AppTheme.System,
    val hiddenModules: Set<HomeModule> = emptySet(),
)

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setTheme(theme: AppTheme)
    suspend fun setModuleHidden(module: HomeModule, hidden: Boolean)
}
