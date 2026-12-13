package app.daylo.feature.settings.presentation

import app.daylo.core.common.settings.AppLanguage
import app.daylo.core.common.settings.AppTheme
import kotlinx.datetime.LocalDate

data class SettingsState(
    val language: AppLanguage = AppLanguage.System,
    val theme: AppTheme = AppTheme.System,
    /** Null until checked. */
    val notificationsAllowed: Boolean? = null,
    /** Android only: battery saving can delay reminders. */
    val batteryRowShown: Boolean = false,
    val batteryUnrestricted: Boolean = true,
    /** When the last backup was made; null when there is none. */
    val lastBackup: LocalDate? = null,
    /** App lock: the phone's fingerprint, face or screen lock is asked when Daylo opens. */
    val appLockOn: Boolean = false,
    /** True while the phone's prompt is open from the switch. */
    val appLockBusy: Boolean = false,
    val aiEnabled: Boolean = false,
    val aiConfigured: Boolean = false,
)

sealed interface SettingsIntent {
    /** Check notifications and battery again (the user may have changed them in the phone's settings). */
    data object Refresh : SettingsIntent
    data class ChangeLanguage(val language: AppLanguage) : SettingsIntent
    data class ChangeTheme(val theme: AppTheme) : SettingsIntent
    data object TurnOnNotifications : SettingsIntent
    data object OpenNotificationSettings : SettingsIntent
    data object OpenBatterySettings : SettingsIntent
    data object SendTestReminder : SettingsIntent
    data object OpenGallery : SettingsIntent
    data object OpenBackup : SettingsIntent
    data object OpenAiSettings : SettingsIntent
    data class AppLock(val on: Boolean) : SettingsIntent
    data object Back : SettingsIntent
}

sealed interface SettingsEffect {
    data object OpenGallery : SettingsEffect
    data object OpenBackup : SettingsEffect
    data object OpenAiSettings : SettingsEffect
    data object Back : SettingsEffect
    data object TestReminderSent : SettingsEffect

    /** App lock can't be turned on: the phone has no PIN, pattern or password. */
    data object LockNeedsScreenLock : SettingsEffect

    /** App lock can't be turned on: the phone's system is too old. */
    data object LockNotSupported : SettingsEffect
}
