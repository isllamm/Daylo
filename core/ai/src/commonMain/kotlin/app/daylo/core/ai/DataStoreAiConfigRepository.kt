package app.daylo.core.ai

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okio.IOException

/**
 * Stores AI toggles under `device_ai_*` DataStore keys so backups never include them,
 * and delegates the API key to platform secure storage ([AiKeyStorage]).
 */
class DataStoreAiConfigRepository(
    private val dataStore: DataStore<Preferences>,
    private val keyStorage: AiKeyStorage,
    defaultApiKey: DefaultAiApiKey = DefaultAiApiKey(),
) : AiConfigRepository {
    private val mutex = Mutex()
    private val keyHint = MutableStateFlow<String?>(null)
    private var keyHydrated = false
    private val defaultKeyNormalized: String? =
        defaultApiKey.value?.filterNot { it.isWhitespace() }?.takeIf { it.isNotEmpty() }

    override val config: Flow<AiConfig> = combine(
        dataStore.data.catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error },
        keyHint.onStart { hydrateKeyHint() },
    ) { prefs, hint ->
        val disabledNames = prefs[DISABLED_SCOPES].orEmpty()
        val allowed = AiScope.entries.filterTo(linkedSetOf()) { it.name !in disabledNames }
        val enabled = prefs[ENABLED] ?: (hint != null && prefs[DEFAULT_KEY_CLEARED] != true && defaultKeyNormalized != null)
        AiConfig(
            enabled = enabled,
            hasApiKey = hint != null,
            keyHint = hint,
            model = AiModel.entries.firstOrNull { it.name == prefs[MODEL] } ?: AiModel.Lite,
            allowedScopes = allowed,
        )
    }.distinctUntilChanged()

    private suspend fun hydrateKeyHint() {
        mutex.withLock {
            if (!keyHydrated) {
                var stored = keyStorage.readKey()?.filterNot { it.isWhitespace() }?.takeIf { it.isNotEmpty() }
                if (stored == null && defaultKeyNormalized != null) {
                    val prefs = dataStore.data
                        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
                        .first()
                    if (prefs[DEFAULT_KEY_CLEARED] != true) {
                        keyStorage.writeKey(defaultKeyNormalized)
                        if (prefs[ENABLED] == null) {
                            dataStore.edit { it[ENABLED] = true }
                        }
                        stored = defaultKeyNormalized
                    }
                }
                keyHint.value = stored?.let(::maskApiKey)
                keyHydrated = true
            }
        }
    }

    override suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[ENABLED] = enabled }
    }

    override suspend fun saveApiKey(rawKey: String) {
        val cleaned = rawKey.filterNot { it.isWhitespace() }
        if (cleaned.isEmpty()) return
        mutex.withLock {
            keyStorage.writeKey(cleaned)
            keyHint.value = maskApiKey(cleaned)
            keyHydrated = true
        }
        dataStore.edit { it[DEFAULT_KEY_CLEARED] = false }
    }

    override suspend fun clearApiKey() {
        mutex.withLock {
            keyStorage.clearKey()
            keyHint.value = null
            keyHydrated = true
        }
        dataStore.edit {
            it[ENABLED] = false
            it[DEFAULT_KEY_CLEARED] = true
        }
    }

    override suspend fun setModel(model: AiModel) {
        dataStore.edit { it[MODEL] = model.name }
    }

    override suspend fun setScopeEnabled(scope: AiScope, enabled: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[DISABLED_SCOPES].orEmpty()
            prefs[DISABLED_SCOPES] = if (enabled) current - scope.name else current + scope.name
        }
    }

    private companion object {
        // device_ prefix guarantees RoomBackupService excludes these from backups.
        val ENABLED = booleanPreferencesKey("device_ai_enabled")
        val MODEL = stringPreferencesKey("device_ai_model")
        val DISABLED_SCOPES = stringSetPreferencesKey("device_ai_disabled_scopes")
        val DEFAULT_KEY_CLEARED = booleanPreferencesKey("device_ai_default_key_cleared")
    }
}
