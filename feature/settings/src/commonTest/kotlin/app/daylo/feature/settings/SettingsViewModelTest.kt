package app.daylo.feature.settings

import app.cash.turbine.test
import app.daylo.core.common.settings.AppLanguage
import app.daylo.core.common.settings.AppSettings
import app.daylo.core.common.settings.AppTheme
import app.daylo.core.testing.FakeSettingsRepository
import app.daylo.core.testing.runViewModelTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsViewModelTest {
    @Test
    fun showsSavedSettings() = runViewModelTest {
        val viewModel = SettingsViewModel(FakeSettingsRepository(AppSettings(AppLanguage.Arabic, AppTheme.Dark)))
        assertEquals(SettingsState(AppLanguage.Arabic, AppTheme.Dark), viewModel.state.value)
    }

    @Test
    fun changingLanguageAndThemeSavesThem() = runViewModelTest {
        val repository = FakeSettingsRepository()
        val viewModel = SettingsViewModel(repository)

        viewModel.onIntent(SettingsIntent.ChangeLanguage(AppLanguage.Arabic))
        viewModel.onIntent(SettingsIntent.ChangeTheme(AppTheme.Light))

        assertEquals(AppSettings(AppLanguage.Arabic, AppTheme.Light), repository.settings.value)
        assertEquals(SettingsState(AppLanguage.Arabic, AppTheme.Light), viewModel.state.value)
    }

    @Test
    fun galleryAndBackAreEffects() = runViewModelTest {
        val viewModel = SettingsViewModel(FakeSettingsRepository())
        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.OpenGallery)
            assertEquals(SettingsEffect.OpenGallery, awaitItem())
            viewModel.onIntent(SettingsIntent.Back)
            assertEquals(SettingsEffect.Back, awaitItem())
        }
    }
}
