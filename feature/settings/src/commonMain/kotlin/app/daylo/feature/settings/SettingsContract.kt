package app.daylo.feature.settings

import app.daylo.core.common.settings.AppLanguage
import app.daylo.core.common.settings.AppTheme

data class SettingsState(
    val language: AppLanguage = AppLanguage.System,
    val theme: AppTheme = AppTheme.System,
    /** Null until checked. */
    val notificationsAllowed: Boolean? = null,
    /** Android only: battery saving can delay reminders. */
    val batteryRowShown: Boolean = false,
    val batteryUnrestricted: Boolean = true,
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
    data object Back : SettingsIntent
}

sealed interface SettingsEffect {
    data object OpenGallery : SettingsEffect
    data object Back : SettingsEffect
    data object TestReminderSent : SettingsEffect
}
