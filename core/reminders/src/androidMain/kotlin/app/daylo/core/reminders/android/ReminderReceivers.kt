package app.daylo.core.reminders.android

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.reminders.ReminderId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The Application class implements this, so receivers can reach the one [ReminderEngine]. */
interface ReminderHost {
    val reminderEngine: ReminderEngine
}

private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

/** Runs [block] off the main thread and keeps the receiver alive until it ends. */
private fun BroadcastReceiver.work(context: Context, block: suspend (ReminderEngine) -> Unit) {
    val engine = (context.applicationContext as? ReminderHost)?.reminderEngine ?: return
    val pending = goAsync()
    receiverScope.launch {
        try {
            block(engine)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("DayloReminders", "Reminder work failed", e)
        } finally {
            pending.finish()
        }
    }
}

/** An alarm went off: show the reminder unless it was already handled in the app, then plan again. */
class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_FIRE -> work(context) { engine ->
                val payload = AndroidReminderScheduler.readPayload(intent)
                if (payload != null && engine.shouldShow(payload.id)) {
                    AndroidNotifications.show(
                        context = context,
                        id = payload.id,
                        channel = payload.channel,
                        text = payload.text,
                        buttons = payload.buttons,
                        sound = payload.sound,
                    )
                }
                engine.refresh()
            }
            ACTION_REPLAN -> work(context) { it.refresh() }
        }
    }

    companion object {
        const val ACTION_FIRE = "app.daylo.reminders.FIRE"
        const val ACTION_REPLAN = "app.daylo.reminders.REPLAN"
        const val EXTRA_ID = "id"
        const val EXTRA_CHANNEL = "channel"
        const val EXTRA_SOUND = "sound"
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
        const val EXTRA_BUTTON_ACTIONS = "button_actions"
        const val EXTRA_BUTTON_TITLES = "button_titles"
    }
}

/** A notification button: Mark taken, Snooze or Skip. */
class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val id = ReminderId.decode(intent.getStringExtra(EXTRA_ID)) ?: return
        val action = ReminderAction.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_ACTION) } ?: return
        AndroidNotifications.dismiss(context, id)
        work(context) { engine -> engine.onAction(id, action) }
    }

    companion object {
        const val ACTION = "app.daylo.reminders.BUTTON"
        const val EXTRA_ID = "id"
        const val EXTRA_ACTION = "action"
    }
}

/** Alarms are lost on restart and need moving when the clock or time zone changes. */
class ReminderSystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val replan = intent.action in setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
        if (replan) work(context) { it.refresh() }
    }
}
