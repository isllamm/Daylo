package app.daylo.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.backup.BackupSettings
import app.daylo.core.common.AppClock
import app.daylo.core.common.settings.SettingsRepository
import app.daylo.core.lock.AppLock
import app.daylo.core.lock.LockSupport
import app.daylo.core.reminders.BatteryOptimization
import app.daylo.core.reminders.NotificationAccess
import app.daylo.core.ui.MviViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class SettingsViewModel(
    private val repository: SettingsRepository,
    private val notifications: NotificationAccess,
    private val battery: BatteryOptimization,
    private val testReminder: TestReminder,
    private val backup: BackupSettings,
    private val appLock: AppLock,
    private val clock: AppClock,
) : MviViewModel<SettingsState, SettingsIntent, SettingsEffect>(SettingsState()) {

    init {
        viewModelScope.launch {
            repository.settings.collect { saved ->
                reduce { copy(language = saved.language, theme = saved.theme) }
            }
        }
        viewModelScope.launch {
            backup.lastBackupAt.collect { at ->
                reduce { copy(lastBackup = at?.toLocalDateTime(clock.timeZone())?.date) }
            }
        }
        viewModelScope.launch {
            appLock.isOn.collect { on -> reduce { copy(appLockOn = on) } }
        }
        onIntent(SettingsIntent.Refresh)
    }

    override suspend fun handle(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.Refresh -> {
                val allowed = notifications.isAllowed()
                reduce {
                    copy(
                        notificationsAllowed = allowed,
                        batteryRowShown = battery.isSupported,
                        batteryUnrestricted = battery.isIgnored(),
                    )
                }
            }
            is SettingsIntent.ChangeLanguage -> repository.setLanguage(intent.language)
            is SettingsIntent.ChangeTheme -> repository.setTheme(intent.theme)
            SettingsIntent.TurnOnNotifications -> {
                val allowed = notifications.request(openSettingsIfBlocked = true)
                reduce { copy(notificationsAllowed = allowed) }
            }
            SettingsIntent.OpenNotificationSettings -> notifications.openSettings()
            SettingsIntent.OpenBatterySettings -> battery.openSettings()
            SettingsIntent.SendTestReminder -> {
                testReminder.send()
                send(SettingsEffect.TestReminderSent)
            }
            SettingsIntent.OpenGallery -> send(SettingsEffect.OpenGallery)
            SettingsIntent.OpenBackup -> send(SettingsEffect.OpenBackup)
            is SettingsIntent.AppLock -> changeAppLock(intent.on)
            SettingsIntent.Back -> send(SettingsEffect.Back)
        }
    }

    private suspend fun changeAppLock(on: Boolean) {
        if (state.value.appLockBusy) return
        reduce { copy(appLockBusy = true) }
        val support = try {
            appLock.turnOn(on)
        } finally {
            reduce { copy(appLockBusy = false) }
        }
        when (support) {
            LockSupport.Ready -> Unit
            LockSupport.NoScreenLock -> send(SettingsEffect.LockNeedsScreenLock)
            LockSupport.NotSupported -> send(SettingsEffect.LockNotSupported)
        }
    }
}
