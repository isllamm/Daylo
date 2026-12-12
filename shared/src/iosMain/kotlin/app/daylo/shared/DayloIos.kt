package app.daylo.shared

import app.daylo.core.lock.IosLockPreviews
import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.reminders.ReminderId
import app.daylo.shared.di.initIosKoin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.koin.core.Koin

/**
 * What Swift calls (iOSApp.swift): start up, notification buttons, background refresh.
 * Errors never cross into Swift: they are printed and the callback still runs.
 */
@Suppress("unused")
object DayloIos {
    val koin: Koin by lazy { initIosKoin() }

    private val reminderEngine: ReminderEngine get() = koin.get()

    private val scope = MainScope()

    /** Call once when the app starts. */
    fun start() {
        reminderEngine.start(scope)
        reminderEngine.refreshSoon()
    }

    /**
     * A notification was tapped. [actionId] is the button ("Taken", "Snooze", "Skip"),
     * or Apple's default id when the notification itself was tapped.
     */
    fun handleNotificationResponse(notificationId: String, actionId: String, onDone: () -> Unit) {
        scope.launch {
            safely {
                val id = ReminderId.decode(notificationId)
                val action = ReminderAction.entries.firstOrNull { it.name == actionId }
                if (id != null && action != null) {
                    reminderEngine.onAction(id, action)
                } else {
                    reminderEngine.refresh()
                }
            }
            onDone()
        }
    }

    /** True while App lock is on: Swift then covers the screen whenever the app is not in front. */
    fun hidesPreviews(): Boolean = IosLockPreviews.hidden

    /** Background refresh (BGAppRefreshTask) and other moments to plan again. */
    fun refreshReminders(onDone: () -> Unit) {
        scope.launch {
            safely { reminderEngine.refresh() }
            onDone()
        }
    }

    private suspend fun safely(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            println("Daylo reminders: $e")
        }
    }
}
