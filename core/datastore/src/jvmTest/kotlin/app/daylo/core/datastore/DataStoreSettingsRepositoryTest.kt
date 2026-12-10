package app.daylo.core.datastore

import app.cash.turbine.test
import app.daylo.core.common.settings.AppLanguage
import app.daylo.core.common.settings.AppSettings
import app.daylo.core.common.settings.AppTheme
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class DataStoreSettingsRepositoryTest {
    private fun newRepository(): DataStoreSettingsRepository {
        val folder = Files.createTempDirectory("daylo-settings").toFile().apply { deleteOnExit() }
        return DataStoreSettingsRepository(createSettingsDataStore(SettingsFile(folder.resolve(SETTINGS_FILE_NAME).absolutePath)))
    }

    @Test
    fun defaultsFollowThePhone() = runTest {
        newRepository().settings.test {
            assertEquals(AppSettings(AppLanguage.System, AppTheme.System), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun savesLanguageAndTheme() = runTest {
        val repository = newRepository()
        repository.settings.test {
            assertEquals(AppSettings(), awaitItem())
            repository.setLanguage(AppLanguage.Arabic)
            assertEquals(AppSettings(language = AppLanguage.Arabic), awaitItem())
            repository.setTheme(AppTheme.Dark)
            assertEquals(AppSettings(AppLanguage.Arabic, AppTheme.Dark), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
