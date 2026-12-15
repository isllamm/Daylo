package app.daylo.core.reminders.android

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import app.daylo.core.reminders.R
import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderButton
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderSound
import app.daylo.core.reminders.ReminderText

/**
 * Foreground media-playback service that plays loud Arabic Takbeer (or system alarm) on
 * [AudioAttributes.USAGE_ALARM], ensuring prayer alerts ring aloud even when the phone ringer is silent/vibrate.
 */
class PrayerAlarmService : Service() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val timeoutRunnable = Runnable { finishRingingAndKeepNotification() }

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var focusRequest: AudioFocusRequest? = null
    private var currentPayload: AndroidReminderScheduler.Payload? = null
    private var completedCycles = 0
    private var stopping = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val payload = intent?.let { AndroidReminderScheduler.readPayload(it) }
        if (payload == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        stopPlaybackResources()
        stopping = false
        completedCycles = 0
        currentPayload = payload
        activeOccurrenceKey = payload.id.occurrenceKey

        AndroidNotifications.ensureChannels(
            this,
            mapOf(payload.channel to payload.channel.name),
        )
        val notification = buildAlarmNotification(payload, ongoing = true)
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(FOREGROUND_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(FOREGROUND_ID, notification)
        }

        acquireWakeLock()
        requestAlarmFocus()
        startVibration()
        startAudio(payload.sound)
        mainHandler.removeCallbacks(timeoutRunnable)
        mainHandler.postDelayed(timeoutRunnable, MAX_RING_MS)

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(timeoutRunnable)
        stopPlaybackResources()
        activeOccurrenceKey = null
        currentPayload = null
        super.onDestroy()
    }

    private fun finishRingingAndKeepNotification() {
        if (stopping) return
        stopping = true
        mainHandler.removeCallbacks(timeoutRunnable)
        stopPlaybackResources()
        val payload = currentPayload
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (payload != null) {
            val trayButtons = payload.buttons.filter { it.action != ReminderAction.Stop }
            AndroidNotifications.showDirect(
                context = this,
                id = payload.id,
                channel = ReminderChannel.PrayerAlert,
                text = payload.text,
                buttons = trayButtons,
            )
        }
        activeOccurrenceKey = null
        stopSelf()
    }

    private fun buildAlarmNotification(
        payload: AndroidReminderScheduler.Payload,
        ongoing: Boolean,
    ): Notification {
        val accent = 0xFF2ED47A.toInt()
        val builder = Notification.Builder(this, AndroidNotifications.channelId(ReminderChannel.PrayerAlert))
            .setSmallIcon(R.drawable.ic_stat_daylo)
            .setColor(accent)
            .setContentTitle(payload.text.title)
            .setContentText(payload.text.body)
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .setDeleteIntent(actionPendingIntent(payload.id, ReminderAction.Stop))
        openAppPendingIntent()?.let(builder::setContentIntent)
        payload.buttons.forEach { button ->
            val icon = Icon.createWithResource(this, R.drawable.ic_stat_daylo)
            builder.addAction(
                Notification.Action.Builder(icon, button.title, actionPendingIntent(payload.id, button.action)).build(),
            )
        }
        return builder.build()
    }

    private fun openAppPendingIntent(): PendingIntent? {
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return null
        launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        return PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun actionPendingIntent(id: ReminderId, action: ReminderAction): PendingIntent {
        val intent = Intent(this, ReminderActionReceiver::class.java)
            .setAction(ReminderActionReceiver.ACTION)
            .setData(Uri.parse("daylo://action/${action.name}/${Uri.encode(id.encode())}"))
            .putExtra(ReminderActionReceiver.EXTRA_ID, id.encode())
            .putExtra(ReminderActionReceiver.EXTRA_ACTION, action.name)
        return PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(PowerManager::class.java) ?: return
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_TAG).apply {
                setReferenceCounted(false)
                acquire(MAX_RING_MS + 5_000L)
            }
        }
    }

    private fun requestAlarmFocus() {
        runCatching {
            val am = getSystemService(AudioManager::class.java) ?: return
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setWillPauseWhenDucked(false)
                .build()
            focusRequest = req
            am.requestAudioFocus(req)
        }
    }

    private fun startAudio(sound: ReminderSound) {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        runCatching {
            val mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(attrs)
                if (sound == ReminderSound.SystemAlarm) {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        ?: throw IllegalStateException("No system alarm URI available")
                    setDataSource(this@PrayerAlarmService, uri)
                    isLooping = true
                } else {
                    val afd = resources.openRawResourceFd(R.raw.prayer_takbeer)
                    afd.use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                    isLooping = false
                    setOnCompletionListener { mp ->
                        completedCycles++
                        if (!stopping && completedCycles < TAKBEER_CYCLES) {
                            runCatching {
                                mp.seekTo(0)
                                mp.start()
                            }.onFailure { finishRingingAndKeepNotification() }
                        } else {
                            finishRingingAndKeepNotification()
                        }
                    }
                }
                setOnErrorListener { _, _, _ ->
                    finishRingingAndKeepNotification()
                    true
                }
                prepare()
                start()
            }
            player = mediaPlayer
        }.onFailure { error ->
            Log.e(TAG, "Failed to play prayer alarm sound", error)
            finishRingingAndKeepNotification()
        }
    }

    private fun startVibration() {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= 31) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Vibrator::class.java)
            }
            vibrator = vib
            if (vib != null && vib.hasVibrator()) {
                val pattern = longArrayOf(0L, 450L, 450L, 450L)
                val amplitudes = intArrayOf(0, 180, 0, 180)
                val effect = if (vib.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(pattern, amplitudes, 0)
                } else {
                    VibrationEffect.createWaveform(pattern, 0)
                }
                vib.vibrate(effect)
            }
        }
    }

    private fun stopPlaybackResources() {
        runCatching {
            player?.apply {
                if (isPlaying) stop()
                release()
            }
        }
        player = null
        runCatching { vibrator?.cancel() }
        vibrator = null
        runCatching {
            focusRequest?.let { req -> getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(req) }
        }
        focusRequest = null
        runCatching {
            wakeLock?.let { wl -> if (wl.isHeld) wl.release() }
        }
        wakeLock = null
    }

    companion object {
        private const val TAG = "PrayerAlarmService"
        private const val WAKE_TAG = "daylo:PrayerAlarm"
        private const val FOREGROUND_ID = 4101
        private const val TAKBEER_CYCLES = 2
        private const val MAX_RING_MS = 35_000L

        @Volatile
        private var activeOccurrenceKey: String? = null

        fun start(
            context: Context,
            id: ReminderId,
            channel: ReminderChannel,
            sound: ReminderSound,
            text: ReminderText,
            buttons: List<ReminderButton>,
        ) {
            val intent = Intent(context, PrayerAlarmService::class.java)
                .putExtra(ReminderAlarmReceiver.EXTRA_ID, id.encode())
                .putExtra(ReminderAlarmReceiver.EXTRA_CHANNEL, channel.name)
                .putExtra(ReminderAlarmReceiver.EXTRA_SOUND, sound.name)
                .putExtra(ReminderAlarmReceiver.EXTRA_TITLE, text.title)
                .putExtra(ReminderAlarmReceiver.EXTRA_BODY, text.body)
                .putExtra(ReminderAlarmReceiver.EXTRA_BUTTON_ACTIONS, buttons.map { it.action.name }.toTypedArray())
                .putExtra(ReminderAlarmReceiver.EXTRA_BUTTON_TITLES, buttons.map { it.title }.toTypedArray())
            try {
                context.startForegroundService(intent)
            } catch (error: RuntimeException) {
                if (Build.VERSION.SDK_INT >= 31 && error is ForegroundServiceStartNotAllowedException) {
                    Log.w(TAG, "Foreground service start disallowed, posting fallback notification", error)
                } else {
                    Log.w(TAG, "PrayerAlarmService start failed, posting fallback notification", error)
                }
                AndroidNotifications.showDirect(context, id, channel, text, buttons)
            }
        }

        fun stop(context: Context, occurrenceKey: String? = null) {
            if (occurrenceKey == null || occurrenceKey == activeOccurrenceKey) {
                runCatching { context.stopService(Intent(context, PrayerAlarmService::class.java)) }
            }
        }
    }
}
