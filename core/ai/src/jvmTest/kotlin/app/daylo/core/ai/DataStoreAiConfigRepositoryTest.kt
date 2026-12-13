package app.daylo.core.ai

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath

class DataStoreAiConfigRepositoryTest {
    private class FakeKeyStorage : AiKeyStorage {
        var value: String? = null
        override suspend fun readKey(): String? = value
        override suspend fun writeKey(key: String) { value = key }
        override suspend fun clearKey() { value = null }
    }

    @Test
    fun usesDeviceOnlyKeysAndMasksStoredApiKey() = runTest {
        val dir = Files.createTempDirectory("daylo-ai-cfg").toFile().apply { deleteOnExit() }
        val dataStore = PreferenceDataStoreFactory.createWithPath(
            produceFile = { dir.resolve("ai.preferences_pb").absolutePath.toPath() },
        )
        val keys = FakeKeyStorage()
        val repo = DataStoreAiConfigRepository(dataStore, keys)

        val initial = repo.config.first()
        assertFalse(initial.enabled)
        assertFalse(initial.hasApiKey)
        assertNull(initial.keyHint)
        assertEquals(AiModel.Lite, initial.model)
        assertEquals(AiScope.entries.toSet(), initial.allowedScopes)

        repo.saveApiKey("  AIzaSyTest\nSecretKey9876  ")
        repo.setEnabled(true)
        repo.setModel(AiModel.Hydrogen)
        repo.setScopeEnabled(AiScope.Medicine, false)

        val updated = repo.config.first()
        assertTrue(updated.enabled)
        assertTrue(updated.hasApiKey)
        assertEquals("AIzaSyTestSecretKey9876", keys.value)
        assertEquals("AIza…9876", updated.keyHint)
        assertEquals(AiModel.Hydrogen, updated.model)
        assertFalse(AiScope.Medicine in updated.allowedScopes)

        val rawPrefKeys = dataStore.data.first().asMap().keys.map { it.name }
        assertTrue(rawPrefKeys.all { it.startsWith("device_") })

        repo.clearApiKey()
        val cleared = repo.config.first()
        assertFalse(cleared.enabled)
        assertFalse(cleared.hasApiKey)
        assertNull(cleared.keyHint)
    }

    @Test
    fun seedsDefaultKeyOnFreshInstallAndRespectsUserRemoval() = runTest {
        val dir = Files.createTempDirectory("daylo-ai-default").toFile().apply { deleteOnExit() }
        val dataStore = PreferenceDataStoreFactory.createWithPath(
            produceFile = { dir.resolve("ai_default.preferences_pb").absolutePath.toPath() },
        )
        val keys = FakeKeyStorage()
        val repo1 = DataStoreAiConfigRepository(dataStore, keys, DefaultAiApiKey("AIzaDefaultTestKey1234"))

        val seeded = repo1.config.first()
        assertTrue(seeded.enabled)
        assertTrue(seeded.hasApiKey)
        assertEquals("AIza…1234", seeded.keyHint)
        assertEquals(AiModel.Lite, seeded.model)
        assertEquals("AIzaDefaultTestKey1234", keys.value)

        val rawPrefKeys = dataStore.data.first().asMap().keys.map { it.name }
        assertTrue(rawPrefKeys.all { it.startsWith("device_") })

        repo1.setEnabled(false)
        val repo2 = DataStoreAiConfigRepository(dataStore, keys, DefaultAiApiKey("AIzaDefaultTestKey1234"))
        val afterDisable = repo2.config.first()
        assertFalse(afterDisable.enabled)
        assertTrue(afterDisable.hasApiKey)

        repo2.clearApiKey()
        val repo3 = DataStoreAiConfigRepository(dataStore, keys, DefaultAiApiKey("AIzaDefaultTestKey1234"))
        val afterClear = repo3.config.first()
        assertFalse(afterClear.enabled)
        assertFalse(afterClear.hasApiKey)
        assertNull(afterClear.keyHint)
        assertNull(keys.value)
    }
}
