package app.daylo.core.reminders

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * A feature that has reminders (medicine, water, later bills). Each one puts itself into the app graph
 * with @ContributesIntoSet, so this module never needs to know the features.
 */
interface ReminderSource {
    /** The start of every rule key this source makes, for example "medicine". */
    val owner: String

    /** Emits whenever the rules may have changed (for example a dose was taken). Must emit once at the start. */
    val changes: Flow<Unit>

    /** The rules to plan from [today] on, with texts already in the app's language. */
    suspend fun rules(today: LocalDate): List<ReminderRule>

    /** Names of this source's notification channels, in the app's language. */
    suspend fun channelNames(): Map<ReminderChannel, String>

    /** False when the reminder is no longer needed (the dose was taken in the app), so it is not shown. */
    suspend fun isDue(id: ReminderId): Boolean

    /** A notification button was pressed. Snooze is handled for every source by [ReminderEngine]. */
    suspend fun onAction(id: ReminderId, action: ReminderAction)
}

/** Shows notifications. One implementation per platform; it never decides *when*, the planner does. */
interface ReminderScheduler {
    val capacity: ReminderCapacity

    /** Makes the waiting reminders exactly [reminders]: new ones are added, ones not in the list are removed. */
    suspend fun replaceAll(reminders: List<PlannedReminder>, channelNames: Map<ReminderChannel, String>)

    /** Shows a notification right away (refill warning, test reminder). */
    suspend fun showNow(reminder: PlannedReminder, channelName: String)

    /** Removes the shown notifications of this occurrence. */
    suspend fun dismiss(id: ReminderId)
}

/** Texts that belong to Daylo itself rather than to a feature. */
interface ReminderSystemTexts {
    suspend fun generalChannelName(): String

    /** iOS: shown after the last planned reminder: "Open Daylo to keep reminders on". */
    suspend fun keepAlive(): ReminderText
}

/** Whether the phone lets Daylo show notifications. */
interface NotificationAccess {
    suspend fun isAllowed(): Boolean

    /**
     * Asks the phone. When the phone will not ask again and [openSettingsIfBlocked] is true,
     * opens Daylo's notification settings instead. Returns whether notifications are allowed now.
     */
    suspend fun request(openSettingsIfBlocked: Boolean): Boolean

    fun openSettings()
}

/** Android only: battery saving can delay reminders unless Daylo is left out of it. */
interface BatteryOptimization {
    val isSupported: Boolean

    /** True when Daylo is already left out of battery saving (or the phone has no such thing). */
    fun isIgnored(): Boolean

    fun openSettings()
}

/** Snapshot of device alarm stream & notification permissions for prayer alarm diagnostics. */
data class AlarmAudioStatus(
    val alarmVolumePercent: Int,
    val isRingerSilent: Boolean,
    val notificationsAllowed: Boolean,
    val canScheduleExactAlarms: Boolean,
)

/** Lets the app inspect/adjust alarm stream volume and silence any ringing prayer alarm. */
interface AlarmAudioControl {
    fun status(): AlarmAudioStatus
    fun showAlarmVolumeUi()
    fun stopActiveAlarm()
}
