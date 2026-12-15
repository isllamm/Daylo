package app.daylo.core.reminders.android

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import app.daylo.core.reminders.AlarmAudioControl
import app.daylo.core.reminders.AlarmAudioStatus
import app.daylo.core.reminders.BatteryOptimization
import app.daylo.core.reminders.NotificationAccess
import java.lang.ref.WeakReference
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android asks for the notification permission from an open screen.
 * MainActivity calls [attach] when it is created and [detach] when it goes away.
 */
object NotificationPermissionBridge {
    private var activity: WeakReference<ComponentActivity>? = null
    private var launcher: ActivityResultLauncher<String>? = null
    private var pending: CompletableDeferred<Boolean>? = null

    fun attach(activity: ComponentActivity) {
        launcher = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            pending?.complete(granted)
            pending = null
        }
        this.activity = WeakReference(activity)
    }

    fun detach(activity: ComponentActivity) {
        if (this.activity?.get() === activity) {
            this.activity = null
            launcher = null
        }
    }

    internal fun shouldShowRationale(permission: String): Boolean =
        activity?.get()?.shouldShowRequestPermissionRationale(permission) ?: false

    /** Null when no screen is open to ask from. */
    internal suspend fun request(permission: String): Boolean? {
        val launcher = launcher ?: return null
        val answer = CompletableDeferred<Boolean>()
        pending = answer
        withContext(Dispatchers.Main) { launcher.launch(permission) }
        return answer.await()
    }
}

class AndroidNotificationAccess(private val context: Context) : NotificationAccess {
    private val store get() = context.getSharedPreferences(AndroidReminderScheduler.STORE, Context.MODE_PRIVATE)

    override suspend fun isAllowed(): Boolean = AndroidNotifications.canPost(context)

    override suspend fun request(openSettingsIfBlocked: Boolean): Boolean {
        if (isAllowed()) return true
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val permissionGranted = Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
        // Android stops showing the question after two "Don't allow"s; then only Settings can turn it on.
        val asked = store.getBoolean(KEY_ASKED, false)
        val blocked = permissionGranted || (asked && !NotificationPermissionBridge.shouldShowRationale(permission))
        if (blocked) {
            if (openSettingsIfBlocked) openSettings()
            return false
        }
        store.edit().putBoolean(KEY_ASKED, true).apply()
        return NotificationPermissionBridge.request(permission) ?: false
    }

    override fun openSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private companion object {
        const val KEY_ASKED = "asked_notifications"
    }
}

class AndroidBatteryOptimization(private val context: Context) : BatteryOptimization {
    override val isSupported: Boolean = true

    override fun isIgnored(): Boolean =
        context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) ?: true

    /** Daylo is not on the Play Store, so it may ask directly to be left out of battery saving. */
    @SuppressLint("BatteryLife")
    override fun openSettings() {
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val list = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(direct) }.onFailure { runCatching { context.startActivity(list) } }
    }
}

class AndroidAlarmAudioControl(private val context: Context) : AlarmAudioControl {
    override fun status(): AlarmAudioStatus {
        val audio = context.getSystemService(AudioManager::class.java)
        val alarmMax = audio?.getStreamMaxVolume(AudioManager.STREAM_ALARM)?.coerceAtLeast(1) ?: 1
        val alarmCurrent = audio?.getStreamVolume(AudioManager.STREAM_ALARM) ?: alarmMax
        val volumePercent = ((alarmCurrent * 100f) / alarmMax).toInt().coerceIn(0, 100)
        val isSilent = audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL
        val alarms = context.getSystemService(AlarmManager::class.java)
        val canExact = Build.VERSION.SDK_INT < 31 || (alarms?.canScheduleExactAlarms() == true)
        return AlarmAudioStatus(
            alarmVolumePercent = volumePercent,
            isRingerSilent = isSilent,
            notificationsAllowed = AndroidNotifications.canPost(context),
            canScheduleExactAlarms = canExact,
        )
    }

    override fun showAlarmVolumeUi() {
        runCatching {
            context.getSystemService(AudioManager::class.java)?.adjustStreamVolume(
                AudioManager.STREAM_ALARM,
                AudioManager.ADJUST_SAME,
                AudioManager.FLAG_SHOW_UI,
            )
        }
    }

    override fun stopActiveAlarm() {
        PrayerAlarmService.stop(context)
    }
}
