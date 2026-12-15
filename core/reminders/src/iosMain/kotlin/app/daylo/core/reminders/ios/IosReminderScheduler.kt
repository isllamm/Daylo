package app.daylo.core.reminders.ios

import app.daylo.core.reminders.PlannedReminder
import app.daylo.core.reminders.ReminderCapacity
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderScheduler
import app.daylo.core.reminders.ReminderSound
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.number
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationAction
import platform.UserNotifications.UNNotificationActionOptionNone
import platform.UserNotifications.UNNotificationCategory
import platform.UserNotifications.UNNotificationCategoryOptionNone
import platform.UserNotifications.UNNotificationInterruptionLevel
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter

/**
 * iOS keeps at most 64 waiting notifications, so the planner fills a budget (medicine first) and
 * the last one says "Open Daylo to keep reminders on". Water uses daily repeating triggers.
 * Triggers use local calendar time, so 08:00 stays 08:00 in a new time zone.
 */
class IosReminderScheduler : ReminderScheduler {
    override val capacity = ReminderCapacity(horizon = 14.days, maxPending = 64, repeatingTriggers = true)

    private val center: UNUserNotificationCenter get() = UNUserNotificationCenter.currentNotificationCenter()

    override suspend fun replaceAll(reminders: List<PlannedReminder>, channelNames: Map<ReminderChannel, String>) {
        center.setNotificationCategories(categories(reminders))
        center.removeAllPendingNotificationRequests()
        reminders.forEach { reminder ->
            center.addNotificationRequest(request(reminder, immediate = false), withCompletionHandler = null)
        }
    }

    override suspend fun showNow(reminder: PlannedReminder, channelName: String) {
        center.setNotificationCategories(categories(listOf(reminder)))
        center.addNotificationRequest(request(reminder, immediate = true), withCompletionHandler = null)
    }

    override suspend fun dismiss(id: ReminderId) {
        center.removeDeliveredNotificationsWithIdentifiers(id.allAttempts().map { it.encode() })
    }

    private fun request(reminder: PlannedReminder, immediate: Boolean): UNNotificationRequest {
        val content = UNMutableNotificationContent()
        content.setTitle(reminder.text.title)
        content.setBody(reminder.text.body)
        content.setThreadIdentifier(reminder.id.ruleKey)
        if (reminder.buttons.isNotEmpty()) content.setCategoryIdentifier(categoryId(reminder))
        // Water is quiet, like its Android channel.
        when {
            reminder.channel == ReminderChannel.Water -> Unit
            reminder.channel == ReminderChannel.PrayerAlert && reminder.sound == ReminderSound.Takbeer -> {
                content.setSound(UNNotificationSound.soundNamed("prayer_takbeer.caf"))
            }
            else -> content.setSound(UNNotificationSound.defaultSound)
        }
        if (reminder.channel == ReminderChannel.MedicineAlert || reminder.channel == ReminderChannel.PrayerAlert) {
            content.setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelTimeSensitive)
        }

        val trigger = if (immediate) {
            null
        } else {
            val local = reminder.local
            val components = NSDateComponents()
            if (!reminder.repeatsDaily) {
                components.year = local.year.toLong()
                components.month = local.month.number.toLong()
                components.day = local.day.toLong()
            }
            components.hour = local.hour.toLong()
            components.minute = local.minute.toLong()
            UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(components, repeats = reminder.repeatsDaily)
        }
        return UNNotificationRequest.requestWithIdentifier(reminder.id.encode(), content, trigger)
    }

    /** One category per set of buttons; the titles are in the app's language, so they are set again on every plan. */
    private fun categories(reminders: List<PlannedReminder>): Set<UNNotificationCategory> =
        reminders.filter { it.buttons.isNotEmpty() }
            .associateBy { categoryId(it) }
            .map { (id, reminder) ->
                val actions = reminder.buttons.map { button ->
                    UNNotificationAction.actionWithIdentifier(button.action.name, button.title, UNNotificationActionOptionNone)
                }
                UNNotificationCategory.categoryWithIdentifier(id, actions, emptyList<String>(), UNNotificationCategoryOptionNone)
            }
            .toSet()

    private fun categoryId(reminder: PlannedReminder): String =
        "daylo." + reminder.channel.name.lowercase() + "." + reminder.buttons.joinToString("-") { it.action.name.lowercase() }
}
