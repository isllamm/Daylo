package app.daylo.core.testing

import app.daylo.core.reminders.NotificationAccess
import app.daylo.core.reminders.PlannedReminder
import app.daylo.core.reminders.ReminderCapacity
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderScheduler
import kotlin.time.Duration.Companion.days

class FakeNotificationAccess(var allowed: Boolean = true, var allowOnRequest: Boolean = true) : NotificationAccess {
    var requests = 0
        private set
    var settingsOpened = 0
        private set

    override suspend fun isAllowed(): Boolean = allowed

    override suspend fun request(openSettingsIfBlocked: Boolean): Boolean {
        requests++
        if (allowOnRequest) allowed = true else if (openSettingsIfBlocked) settingsOpened++
        return allowed
    }

    override fun openSettings() {
        settingsOpened++
    }
}

/** Remembers what was scheduled and shown, so tests can look. */
class FakeReminderScheduler(
    override val capacity: ReminderCapacity = ReminderCapacity(horizon = 3.days, maxPending = null, repeatingTriggers = false),
) : ReminderScheduler {
    var scheduled: List<PlannedReminder> = emptyList()
        private set
    var channelNames: Map<ReminderChannel, String> = emptyMap()
        private set
    val shown = mutableListOf<PlannedReminder>()
    val dismissed = mutableListOf<ReminderId>()

    override suspend fun replaceAll(reminders: List<PlannedReminder>, channelNames: Map<ReminderChannel, String>) {
        scheduled = reminders
        this.channelNames = channelNames
    }

    override suspend fun showNow(reminder: PlannedReminder, channelName: String) {
        shown += reminder
    }

    override suspend fun dismiss(id: ReminderId) {
        dismissed += id
    }
}
