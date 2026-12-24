package app.daylo.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import app.daylo.core.common.settings.AppLanguage
import app.daylo.core.common.settings.AppSettings
import app.daylo.core.common.settings.AppTheme
import app.daylo.core.common.settings.HomeModule
import app.daylo.core.common.settings.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import okio.IOException
import okio.Path.Companion.toPath

/** Where the settings file lives. Each platform gives its own path. */
class SettingsFile(val path: String)

const val SETTINGS_FILE_NAME = "settings.preferences_pb"

class DataStoreSettingsRepository(private val dataStore: DataStore<Preferences>) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences ->
            val hidden = preferences[HIDDEN_MODULES]
                .orEmpty()
                .mapNotNull { name -> HomeModule.entries.firstOrNull { it.name == name } }
                .toSet()
            AppSettings(
                language = preferences[LANGUAGE].toEnum(AppLanguage.System),
                theme = preferences[THEME].toEnum(AppTheme.System),
                hiddenModules = hidden,
            )
        }
        .distinctUntilChanged()

    override suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[LANGUAGE] = language.name }
    }

    override suspend fun setTheme(theme: AppTheme) {
        dataStore.edit { it[THEME] = theme.name }
    }

    override suspend fun setModuleHidden(module: HomeModule, hidden: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[HIDDEN_MODULES].orEmpty()
            prefs[HIDDEN_MODULES] = if (hidden) current + module.name else current - module.name
        }
    }

    private companion object {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val HIDDEN_MODULES = stringSetPreferencesKey("hidden_modules")
    }
}

/** Unknown or missing values fall back to the default instead of crashing. */
private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
    enumValues<E>().firstOrNull { it.name == this } ?: default

fun createSettingsDataStore(file: SettingsFile): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { file.path.toPath() })
