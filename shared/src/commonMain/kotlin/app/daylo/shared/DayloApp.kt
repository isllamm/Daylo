package app.daylo.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.settings.SettingsRepository
import app.daylo.core.common.settings.AppTheme
import app.daylo.core.designsystem.component.DayloDateTexts
import app.daylo.core.designsystem.component.DayloGlintRoot
import app.daylo.core.designsystem.component.LocalDayloDates
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.theme.DayloTheme
import app.daylo.core.lock.AppLock
import app.daylo.core.lock.LockState
import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.dayMonth
import app.daylo.core.ui.isRtlLanguage
import app.daylo.core.ui.monthYear
import app.daylo.core.ui.weekdayNarrow
import app.daylo.shared.lock.LockCover
import app.daylo.shared.navigation.AppNavigator
import app.daylo.shared.share.SharedText
import app.daylo.shared.widget.WidgetLaunchTarget
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import org.koin.compose.koinInject

/**
 * The whole app. Reads the saved language and theme first, then draws.
 * Changing the language redraws everything under [key], and Arabic flips the layout to right-to-left.
 */
@Composable
fun DayloApp(
    showDeveloperTools: Boolean,
    shares: StateFlow<SharedText?> = NoShares,
    onShareHandled: () -> Unit = {},
    widgetTarget: StateFlow<WidgetLaunchTarget?> = NoWidgetTarget,
    onWidgetTargetHandled: () -> Unit = {},
) {
    val appLock: AppLock = koinInject()
    val settingsRepository: SettingsRepository = koinInject()
    val reminderEngine: ReminderEngine = koinInject()
    val lockState by appLock.state.collectAsStateWithLifecycle()
    val lockScope = rememberCoroutineScope()
    // Undispatched: when the lock is due, the cover goes up before the first frame is drawn.
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        lockScope.launch(start = CoroutineStart.UNDISPATCHED) { appLock.onForeground() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { appLock.onBackground() }

    val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
    val current = settings ?: return
    // Kept outside key() so the open tabs survive a language change.
    val navigator = rememberSaveable(saver = AppNavigator.Saver) { AppNavigator() }
    // Coming back to the app is a good moment to plan reminders again (a new day, a changed clock).
    LifecycleEventEffect(Lifecycle.Event.ON_START) { reminderEngine.refreshSoon() }

    CompositionLocalProvider(LocalAppLocale provides current.language.tag) {
        val language = LocalAppLocale.current
        key(language) {
            val direction = if (isRtlLanguage(language)) LayoutDirection.Rtl else LayoutDirection.Ltr
            val numbers: (Long) -> String = remember(language) { { value -> DayloFormat.number(value, language) } }
            val dates = remember(language) { AppDateTexts(language) }
            CompositionLocalProvider(
                LocalLayoutDirection provides direction,
                LocalDayloNumbers provides numbers,
                LocalDayloDates provides dates,
            ) {
                val dark = when (current.theme) {
                    AppTheme.System -> isSystemInDarkTheme()
                    AppTheme.Light -> false
                    AppTheme.Dark -> true
                }
                DayloTheme(darkTheme = dark) {
                    DayloGlintRoot {
                        val covered = lockState != LockState.Open
                        val focus = LocalFocusManager.current
                        // Closes the keyboard, so it doesn't stay up over the lock.
                        LaunchedEffect(covered) { if (covered) focus.clearFocus(force = true) }
                        Box(Modifier.fillMaxSize()) {
                            // Kept under the cover, so unlocking returns to the same screen with nothing lost.
                            // While covered, screen readers can't read it either.
                            Box(if (covered) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()) {
                                AppShell(navigator, showDeveloperTools, shares, onShareHandled, widgetTarget, onWidgetTargetHandled)
                            }
                            if (covered) {
                                LockCover(
                                    showUnlock = lockState == LockState.Locked,
                                    onShow = { appLock.unlockOnShow() },
                                    onUnlock = { lockScope.launch { appLock.unlock() } },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** For platforms that can't share into Daylo yet. */
private val NoShares: StateFlow<SharedText?> = MutableStateFlow(null)

/** For platforms without home-screen widget deep-links yet. */
private val NoWidgetTarget: StateFlow<WidgetLaunchTarget?> = MutableStateFlow(null)

/** Dates for the design system's date picker, in the app's language. */
private class AppDateTexts(private val language: String) : DayloDateTexts {
    override fun monthYear(month: YearMonth): String = DayloFormat.monthYear(month, language)
    override fun dayMonth(date: LocalDate): String = DayloFormat.dayMonth(date, language)
    override fun fullDate(date: LocalDate): String = DayloFormat.longDate(date, language)
    override fun weekdayNarrow(date: LocalDate): String = DayloFormat.weekdayNarrow(date, language)
}
