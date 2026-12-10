package app.daylo.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.settings.AppTheme
import app.daylo.core.designsystem.theme.DayloTheme
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.isRtlLanguage
import app.daylo.shared.di.AppGraph
import app.daylo.shared.navigation.AppNavigator
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory

/**
 * The whole app. Reads the saved language and theme first, then draws.
 * Changing the language redraws everything under [key], and Arabic flips the layout to right-to-left.
 */
@Composable
fun DayloApp(graph: AppGraph, showDeveloperTools: Boolean) {
    val settings by graph.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
    val current = settings ?: return
    // Kept outside key() so the open tabs survive a language change.
    val navigator = rememberSaveable(saver = AppNavigator.Saver) { AppNavigator() }

    CompositionLocalProvider(LocalAppLocale provides current.language.tag) {
        val language = LocalAppLocale.current
        key(language) {
            val direction = if (isRtlLanguage(language)) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(
                LocalLayoutDirection provides direction,
                LocalMetroViewModelFactory provides graph.metroViewModelFactory,
            ) {
                val dark = when (current.theme) {
                    AppTheme.System -> isSystemInDarkTheme()
                    AppTheme.Light -> false
                    AppTheme.Dark -> true
                }
                DayloTheme(darkTheme = dark) {
                    AppShell(navigator, showDeveloperTools)
                }
            }
        }
    }
}
