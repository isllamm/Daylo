package app.daylo.core.reminders.android

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import app.daylo.core.reminders.PlannedReminder
import app.daylo.core.reminders.ReminderButton
import app.daylo.core.reminders.ReminderCapacity
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderScheduler
import app.daylo.core.reminders.ReminderSound
import app.daylo.core.reminders.ReminderText
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One exact alarm per reminder (AlarmManager.setExactAndAllowWhileIdle), so battery saving can't delay a dose.
 * Only the next few days are planned; every fired alarm, restart and app start plans again,
 * and a quiet "plan again" alarm runs at least twice a day.
 */
class AndroidReminderScheduler(private val context: Context) : ReminderScheduler {
    override val capacity = ReminderCapacity(horizon = 3.days, maxPending = null, repeatingTriggers = false)

    private val alarms: AlarmManager get() = context.getSystemService(AlarmManager::class.java)
    private val store get() = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)

    override suspend fun replaceAll(reminders: List<PlannedReminder>, channelNames: Map<ReminderChannel, String>) =
        withContext(Dispatchers.Default) {
            AndroidNotifications.ensureChannels(context, channelNames)
            val wanted = reminders.associateBy { it.id.encode() }
            val before = store.getStringSet(KEY_IDS, emptySet()).orEmpty()
            (before - wanted.keys).forEach { encoded -> ReminderId.decode(encoded)?.let(::cancel) }
            wanted.values.forEach(::schedule)
            store.edit().putStringSet(KEY_IDS, wanted.keys).apply()
            scheduleReplan(System.currentTimeMillis() + 12.hours.inWholeMilliseconds)
        }

    override suspend fun showNow(reminder: PlannedReminder, channelName: String) = withContext(Dispatchers.Default) {
        AndroidNotifications.ensureChannels(context, mapOf(reminder.channel to channelName))
        AndroidNotifications.show(context, reminder.id, reminder.channel, reminder.text, reminder.buttons, reminder.sound)
    }

    override suspend fun dismiss(id: ReminderId) {
        AndroidNotifications.dismiss(context, id)
    }

    private fun schedule(reminder: PlannedReminder) {
        val operation = fireIntent(reminder.id, reminder, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val at = reminder.at.toEpochMilliseconds()
        val canExact = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()
        when {
            !canExact -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
            reminder.channel == ReminderChannel.MedicineAlert || reminder.channel == ReminderChannel.PrayerAlert -> {
                val info = AlarmManager.AlarmClockInfo(at, showClockIntent())
                alarms.setAlarmClock(info, operation)
            }
            else -> alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
        }
    }

    private fun showClockIntent(): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        return PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun cancel(id: ReminderId) {
        fireIntent(id, reminder = null, flags = PendingIntent.FLAG_NO_CREATE)?.let { operation ->
            alarms.cancel(operation)
            operation.cancel()
        }
    }

    private fun scheduleReplan(at: Long) {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
            .setAction(ReminderAlarmReceiver.ACTION_REPLAN)
            .setData(Uri.parse("daylo://replan"))
        val operation = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
    }

    /** The alarm carries everything needed to show the notification, even if the app was closed. */
    private fun fireIntent(id: ReminderId, reminder: PlannedReminder?, flags: Int): PendingIntent? {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
            .setAction(ReminderAlarmReceiver.ACTION_FIRE)
            .setData(Uri.parse("daylo://reminder/${Uri.encode(id.encode())}"))
        if (reminder != null) {
            intent.putExtra(ReminderAlarmReceiver.EXTRA_ID, id.encode())
                .putExtra(ReminderAlarmReceiver.EXTRA_CHANNEL, reminder.channel.name)
                .putExtra(ReminderAlarmReceiver.EXTRA_SOUND, reminder.sound.name)
                .putExtra(ReminderAlarmReceiver.EXTRA_TITLE, reminder.text.title)
                .putExtra(ReminderAlarmReceiver.EXTRA_BODY, reminder.text.body)
                .putExtra(ReminderAlarmReceiver.EXTRA_BUTTON_ACTIONS, reminder.buttons.map { it.action.name }.toTypedArray())
                .putExtra(ReminderAlarmReceiver.EXTRA_BUTTON_TITLES, reminder.buttons.map { it.title }.toTypedArray())
        }
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or flags)
    }

    internal companion object {
        const val STORE = "daylo_reminders"
        const val KEY_IDS = "scheduled_ids"

        fun readPayload(intent: Intent): Payload? {
            val id = ReminderId.decode(intent.getStringExtra(ReminderAlarmReceiver.EXTRA_ID)) ?: return null
            val channel = ReminderChannel.entries.firstOrNull { it.name == intent.getStringExtra(ReminderAlarmReceiver.EXTRA_CHANNEL) }
                ?: ReminderChannel.General
            val sound = ReminderSound.entries.firstOrNull { it.name == intent.getStringExtra(ReminderAlarmReceiver.EXTRA_SOUND) }
                ?: ReminderSound.Default
            val actions = intent.getStringArrayExtra(ReminderAlarmReceiver.EXTRA_BUTTON_ACTIONS).orEmpty()
            val titles = intent.getStringArrayExtra(ReminderAlarmReceiver.EXTRA_BUTTON_TITLES).orEmpty()
            val buttons = actions.zip(titles).mapNotNull { (action, title) ->
                app.daylo.core.reminders.ReminderAction.entries.firstOrNull { it.name == action }?.let { ReminderButton(it, title) }
            }
            val text = ReminderText(
                title = intent.getStringExtra(ReminderAlarmReceiver.EXTRA_TITLE).orEmpty(),
                body = intent.getStringExtra(ReminderAlarmReceiver.EXTRA_BODY).orEmpty(),
            )
            return Payload(id, channel, sound, text, buttons)
        }
    }

    internal data class Payload(
        val id: ReminderId,
        val channel: ReminderChannel,
        val sound: ReminderSound,
        val text: ReminderText,
        val buttons: List<ReminderButton>,
    )
}
