package app.daylo.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.settings.AppTheme
import app.daylo.core.designsystem.component.DayloDateTexts
import app.daylo.core.designsystem.component.LocalDayloDates
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.theme.DayloTheme
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.dayMonth
import app.daylo.core.ui.isRtlLanguage
import app.daylo.core.ui.monthYear
import app.daylo.core.ui.weekdayNarrow
import app.daylo.shared.di.AppGraph
import app.daylo.shared.navigation.AppNavigator
import app.daylo.shared.share.SharedText
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/**
 * The whole app. Reads the saved language and theme first, then draws.
 * Changing the language redraws everything under [key], and Arabic flips the layout to right-to-left.
 */
@Composable
fun DayloApp(
    graph: AppGraph,
    showDeveloperTools: Boolean,
    shares: StateFlow<SharedText?> = NoShares,
    onShareHandled: () -> Unit = {},
) {
    val settings by graph.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
    val current = settings ?: return
    // Kept outside key() so the open tabs survive a language change.
    val navigator = rememberSaveable(saver = AppNavigator.Saver) { AppNavigator() }
    // Coming back to the app is a good moment to plan reminders again (a new day, a changed clock).
    LifecycleEventEffect(Lifecycle.Event.ON_START) { graph.reminderEngine.refreshSoon() }

    CompositionLocalProvider(LocalAppLocale provides current.language.tag) {
        val language = LocalAppLocale.current
        key(language) {
            val direction = if (isRtlLanguage(language)) LayoutDirection.Rtl else LayoutDirection.Ltr
            val numbers: (Long) -> String = remember(language) { { value -> DayloFormat.number(value, language) } }
            val dates = remember(language) { AppDateTexts(language) }
            CompositionLocalProvider(
                LocalLayoutDirection provides direction,
                LocalMetroViewModelFactory provides graph.metroViewModelFactory,
                LocalDayloNumbers provides numbers,
                LocalDayloDates provides dates,
            ) {
                val dark = when (current.theme) {
                    AppTheme.System -> isSystemInDarkTheme()
                    AppTheme.Light -> false
                    AppTheme.Dark -> true
                }
                DayloTheme(darkTheme = dark) {
                    AppShell(navigator, showDeveloperTools, shares, onShareHandled)
                }
            }
        }
    }
}

/** For platforms that can't share into Daylo yet. */
private val NoShares: StateFlow<SharedText?> = MutableStateFlow(null)

/** Dates for the design system's date picker, in the app's language. */
private class AppDateTexts(private val language: String) : DayloDateTexts {
    override fun monthYear(month: YearMonth): String = DayloFormat.monthYear(month, language)
    override fun dayMonth(date: LocalDate): String = DayloFormat.dayMonth(date, language)
    override fun fullDate(date: LocalDate): String = DayloFormat.longDate(date, language)
    override fun weekdayNarrow(date: LocalDate): String = DayloFormat.weekdayNarrow(date, language)
}
