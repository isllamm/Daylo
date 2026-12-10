package app.daylo.core.reminders.android

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import app.daylo.core.reminders.R
import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderButton
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderText

/** Builds and shows Daylo's notifications. The texts arrive ready, in the app's language. */
internal object AndroidNotifications {
    private const val NOTIFICATION_ID = 1
    private const val ACCENT = 0xFF2ED47A.toInt()

    fun channelId(channel: ReminderChannel): String = "daylo." + channel.name.lowercase()

    /** Creating a channel again only updates its name, so this is safe to call every time. */
    fun ensureChannels(context: Context, names: Map<ReminderChannel, String>) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        names.forEach { (channel, name) ->
            val importance = when (channel) {
                ReminderChannel.Medicine -> NotificationManager.IMPORTANCE_HIGH
                ReminderChannel.Water -> NotificationManager.IMPORTANCE_LOW
                ReminderChannel.Bills -> NotificationManager.IMPORTANCE_DEFAULT
                ReminderChannel.General -> NotificationManager.IMPORTANCE_DEFAULT
            }
            manager.createNotificationChannel(NotificationChannel(channelId(channel), name, importance))
        }
    }

    fun canPost(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val permission = Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return permission && manager.areNotificationsEnabled()
    }

    fun show(context: Context, id: ReminderId, channel: ReminderChannel, text: ReminderText, buttons: List<ReminderButton>) {
        if (!canPost(context)) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val builder = Notification.Builder(context, channelId(channel))
            .setSmallIcon(R.drawable.ic_stat_daylo)
            .setColor(ACCENT)
            .setContentTitle(text.title)
            .setContentText(text.body)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
        openAppIntent(context)?.let(builder::setContentIntent)
        buttons.forEach { button ->
            val icon = Icon.createWithResource(context, R.drawable.ic_stat_daylo)
            builder.addAction(Notification.Action.Builder(icon, button.title, actionIntent(context, id, button.action)).build())
        }
        // One notification per occurrence: a follow-up or a snoozed reminder replaces the first one.
        manager.notify(id.occurrenceKey, NOTIFICATION_ID, builder.build())
    }

    fun dismiss(context: Context, id: ReminderId) {
        context.getSystemService(NotificationManager::class.java)?.cancel(id.occurrenceKey, NOTIFICATION_ID)
    }

    private fun openAppIntent(context: Context): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        return PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun actionIntent(context: Context, id: ReminderId, action: ReminderAction): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java)
            .setAction(ReminderActionReceiver.ACTION)
            // The data makes each button's intent unique, so they don't overwrite each other.
            .setData(Uri.parse("daylo://action/${action.name}/${Uri.encode(id.encode())}"))
            .putExtra(ReminderActionReceiver.EXTRA_ID, id.encode())
            .putExtra(ReminderActionReceiver.EXTRA_ACTION, action.name)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
