package app.daylo.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.common.settings.SettingsRepository
import app.daylo.core.ui.MviViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class SettingsViewModel(
    private val repository: SettingsRepository,
) : MviViewModel<SettingsState, SettingsIntent, SettingsEffect>(SettingsState()) {

    init {
        viewModelScope.launch {
            repository.settings.collect { saved ->
                reduce { copy(language = saved.language, theme = saved.theme) }
            }
        }
    }

    override suspend fun handle(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.ChangeLanguage -> repository.setLanguage(intent.language)
            is SettingsIntent.ChangeTheme -> repository.setTheme(intent.theme)
            SettingsIntent.OpenGallery -> send(SettingsEffect.OpenGallery)
            SettingsIntent.Back -> send(SettingsEffect.Back)
        }
    }
}
