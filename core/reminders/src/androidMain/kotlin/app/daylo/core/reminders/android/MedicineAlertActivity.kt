package app.daylo.core.reminders.android

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderButton
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderText
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

internal object ActiveMedicineAlerts {
    private val active = ConcurrentHashMap<String, WeakReference<MedicineAlertActivity>>()

    fun register(occurrenceKey: String, activity: MedicineAlertActivity) {
        active[occurrenceKey] = WeakReference(activity)
    }

    fun unregister(occurrenceKey: String, activity: MedicineAlertActivity) {
        val current = active[occurrenceKey]?.get()
        if (current == null || current === activity) active.remove(occurrenceKey)
    }

    fun finish(occurrenceKey: String) {
        val activity = active.remove(occurrenceKey)?.get() ?: return
        activity.runOnUiThread {
            if (!activity.isFinishing && !activity.isDestroyed) activity.finish()
        }
    }
}

/**
 * Full-screen lock-screen alert for medicines configured with a strong alarm.
 * Built with plain Android views (no Material dependency) to match Daylo's dark surface palette.
 */
class MedicineAlertActivity : Activity() {
    private var occurrenceKey: String? = null
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val stopAlertRunnable = Runnable { stopRinging() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLockScreenDisplay()

        val payload = AndroidReminderScheduler.readPayload(intent)
        if (payload == null) {
            finish()
            return
        }
        occurrenceKey = payload.id.occurrenceKey
        ActiveMedicineAlerts.register(payload.id.occurrenceKey, this)

        setContentView(buildContentView(payload))
        startRinging()
        mainHandler.postDelayed(stopAlertRunnable, AUTO_SILENCE_MS)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val payload = AndroidReminderScheduler.readPayload(intent) ?: return
        occurrenceKey?.let { ActiveMedicineAlerts.unregister(it, this) }
        occurrenceKey = payload.id.occurrenceKey
        ActiveMedicineAlerts.register(payload.id.occurrenceKey, this)
        setContentView(buildContentView(payload))
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(stopAlertRunnable)
        stopRinging()
        occurrenceKey?.let { ActiveMedicineAlerts.unregister(it, this) }
        super.onDestroy()
    }

    private fun enableLockScreenDisplay() {
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = ColorBg
        window.navigationBarColor = ColorBg
    }

    private fun buildContentView(payload: AndroidReminderScheduler.Payload): FrameLayout {
        val root = FrameLayout(this).apply {
            setBackgroundColor(ColorBg)
            val pad = dp(24)
            setPadding(pad, pad, pad, pad)
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = roundedDrawable(ColorSurface, dp(24))
            val pad = dp(24)
            setPadding(pad, dp(28), pad, dp(24))
        }

        val titleView = TextView(this).apply {
            text = payload.text.title
            setTextColor(ColorText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        card.addView(titleView)

        if (payload.text.body.isNotBlank()) {
            val bodyView = TextView(this).apply {
                text = payload.text.body
                setTextColor(ColorMuted)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(8) }
            }
            card.addView(bodyView)
        }

        val buttonsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(24) }
        }

        payload.buttons.forEachIndexed { index, button ->
            val (bg, fg) = when (button.action) {
                ReminderAction.Taken -> ColorGreen to ColorInk
                ReminderAction.Snooze -> ColorYellow to ColorInk
                ReminderAction.Skip, ReminderAction.Stop -> ColorSurfaceAlt to ColorText
            }
            val buttonView = TextView(this).apply {
                text = button.title
                setTextColor(fg)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
                background = roundedDrawable(bg, dp(999))
                setPadding(dp(20), dp(14), dp(20), dp(14))
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply {
                    if (index > 0) topMargin = dp(10)
                }
                setOnClickListener { dispatchAction(payload.id, button.action) }
            }
            buttonsContainer.addView(buttonView)
        }

        card.addView(buttonsContainer)

        val cardParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER,
        )
        root.addView(card, cardParams)
        return root
    }

    private fun dispatchAction(id: ReminderId, action: ReminderAction) {
        mainHandler.removeCallbacks(stopAlertRunnable)
        stopRinging()
        val broadcast = Intent(this, ReminderActionReceiver::class.java)
            .setAction(ReminderActionReceiver.ACTION)
            .setData(Uri.parse("daylo://action/${action.name}/${Uri.encode(id.encode())}"))
            .putExtra(ReminderActionReceiver.EXTRA_ID, id.encode())
            .putExtra(ReminderActionReceiver.EXTRA_ACTION, action.name)
        sendBroadcast(broadcast)
        finish()
    }

    private fun startRinging() {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (uri != null) {
                ringtone = RingtoneManager.getRingtone(this, uri)?.apply {
                    audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    if (Build.VERSION.SDK_INT >= 28) isLooping = true
                    play()
                }
            }
        }
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= 31) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Vibrator::class.java)
            }
            vibrator = vib
            if (vib != null && vib.hasVibrator()) {
                val pattern = longArrayOf(0L, 500L, 400L, 500L)
                val amplitudes = intArrayOf(0, 200, 0, 200)
                val effect = if (vib.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(pattern, amplitudes, 0)
                } else {
                    VibrationEffect.createWaveform(pattern, 0)
                }
                vib.vibrate(effect)
            }
        }
    }

    private fun stopRinging() {
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun roundedDrawable(color: Int, radiusPx: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radiusPx.toFloat()
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics,
    ).toInt()

    companion object {
        private const val AUTO_SILENCE_MS = 60_000L
        private const val ColorBg = 0xFF0E1114.toInt()
        private const val ColorSurface = 0xFF181D22.toInt()
        private const val ColorSurfaceAlt = 0xFF262D35.toInt()
        private const val ColorText = 0xFFF2F4F7.toInt()
        private const val ColorMuted = 0xFF9AA4B2.toInt()
        private const val ColorGreen = 0xFF2ED47A.toInt()
        private const val ColorYellow = 0xFFF5C451.toInt()
        private const val ColorInk = 0xFF0E1114.toInt()

        fun launchPendingIntent(
            context: Context,
            id: ReminderId,
            channel: ReminderChannel,
            text: ReminderText,
            buttons: List<ReminderButton>,
        ): PendingIntent {
            val intent = Intent(context, MedicineAlertActivity::class.java)
                .setData(Uri.parse("daylo://alert/${Uri.encode(id.encode())}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(ReminderAlarmReceiver.EXTRA_ID, id.encode())
                .putExtra(ReminderAlarmReceiver.EXTRA_CHANNEL, channel.name)
                .putExtra(ReminderAlarmReceiver.EXTRA_TITLE, text.title)
                .putExtra(ReminderAlarmReceiver.EXTRA_BODY, text.body)
                .putExtra(ReminderAlarmReceiver.EXTRA_BUTTON_ACTIONS, buttons.map { it.action.name }.toTypedArray())
                .putExtra(ReminderAlarmReceiver.EXTRA_BUTTON_TITLES, buttons.map { it.title }.toTypedArray())
            return PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }
    }
}
