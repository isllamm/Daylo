package app.daylo.feature.settings.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.settings.domain.model.AppLockOutcome
import app.daylo.feature.settings.domain.usecase.ChangeLanguageUseCase
import app.daylo.feature.settings.domain.usecase.ChangeThemeUseCase
import app.daylo.feature.settings.domain.usecase.CheckDevicePermissionsUseCase
import app.daylo.feature.settings.domain.usecase.ObserveAiSettingsUseCase
import app.daylo.feature.settings.domain.usecase.ObserveAppLockUseCase
import app.daylo.feature.settings.domain.usecase.ObserveLastBackupAtUseCase
import app.daylo.feature.settings.domain.usecase.ObserveSettingsUseCase
import app.daylo.feature.settings.domain.usecase.OpenBatterySettingsUseCase
import app.daylo.feature.settings.domain.usecase.OpenNotificationSettingsUseCase
import app.daylo.feature.settings.domain.usecase.RequestNotificationsUseCase
import app.daylo.feature.settings.domain.usecase.SendTestReminderUseCase
import app.daylo.feature.settings.domain.usecase.ToggleAppLockUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime

class SettingsStore(
    private val observeSettings: ObserveSettingsUseCase,
    private val changeLanguage: ChangeLanguageUseCase,
    private val changeTheme: ChangeThemeUseCase,
    private val observeAppLock: ObserveAppLockUseCase,
    private val toggleAppLock: ToggleAppLockUseCase,
    private val observeLastBackupAt: ObserveLastBackupAtUseCase,
    private val observeAiSettings: ObserveAiSettingsUseCase,
    private val checkDevicePermissions: CheckDevicePermissionsUseCase,
    private val requestNotifications: RequestNotificationsUseCase,
    private val openNotificationSettings: OpenNotificationSettingsUseCase,
    private val openBatterySettings: OpenBatterySettingsUseCase,
    private val sendTestReminder: SendTestReminderUseCase,
    private val clock: AppClock,
) : BaseUdfStore<SettingsState, SettingsIntent, SettingsEffect>(SettingsState()) {

    override fun onStart(scope: CoroutineScope) {
        scope.launch {
            observeSettings().collect { saved ->
                reduce { copy(language = saved.language, theme = saved.theme) }
            }
        }
        scope.launch {
            observeLastBackupAt().collect { at ->
                reduce { copy(lastBackup = at?.toLocalDateTime(clock.timeZone())?.date) }
            }
        }
        scope.launch {
            observeAppLock().collect { on -> reduce { copy(appLockOn = on) } }
        }
        scope.launch {
            observeAiSettings().collect { ai ->
                reduce { copy(aiEnabled = ai.enabled, aiConfigured = ai.hasApiKey) }
            }
        }
        onIntent(SettingsIntent.Refresh)
    }

    override suspend fun handle(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.Refresh -> {
                val status = checkDevicePermissions()
                reduce {
                    copy(
                        notificationsAllowed = status.notificationsAllowed,
                        batteryRowShown = status.batterySupported,
                        batteryUnrestricted = status.batteryUnrestricted,
                    )
                }
            }
            is SettingsIntent.ChangeLanguage -> changeLanguage(intent.language)
            is SettingsIntent.ChangeTheme -> changeTheme(intent.theme)
            SettingsIntent.TurnOnNotifications -> {
                val allowed = requestNotifications(openSettingsIfBlocked = true)
                reduce { copy(notificationsAllowed = allowed) }
            }
            SettingsIntent.OpenNotificationSettings -> openNotificationSettings()
            SettingsIntent.OpenBatterySettings -> openBatterySettings()
            SettingsIntent.SendTestReminder -> {
                sendTestReminder()
                send(SettingsEffect.TestReminderSent)
            }
            SettingsIntent.OpenGallery -> send(SettingsEffect.OpenGallery)
            SettingsIntent.OpenBackup -> send(SettingsEffect.OpenBackup)
            SettingsIntent.OpenAiSettings -> send(SettingsEffect.OpenAiSettings)
            is SettingsIntent.AppLock -> changeAppLock(intent.on)
            SettingsIntent.Back -> send(SettingsEffect.Back)
        }
    }

    private suspend fun changeAppLock(on: Boolean) {
        if (state.value.appLockBusy) return
        reduce { copy(appLockBusy = true) }
        val outcome = try {
            toggleAppLock(on)
        } finally {
            reduce { copy(appLockBusy = false) }
        }
        when (outcome) {
            AppLockOutcome.Ready -> Unit
            AppLockOutcome.NoScreenLock -> send(SettingsEffect.LockNeedsScreenLock)
            AppLockOutcome.NotSupported -> send(SettingsEffect.LockNotSupported)
        }
    }
}

class SettingsViewModel(store: SettingsStore) :
    UdfViewModel<SettingsState, SettingsIntent, SettingsEffect>(store)
