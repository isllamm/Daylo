package app.daylo.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.daylo.core.backup.android.BackupFilesBridge
import app.daylo.core.lock.android.DeviceLockBridge
import app.daylo.core.reminders.android.NotificationPermissionBridge
import app.daylo.shared.DayloApp
import app.daylo.shared.share.SharedText
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    /** Text shared to Daylo through this screen; the app clears it once saved. */
    private val shares = MutableStateFlow<SharedText?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Must be set up before the screen starts, so the app can ask for notification permission later.
        NotificationPermissionBridge.attach(this)
        // Same for the "save as" and "open" screens used by backups.
        BackupFilesBridge.attach(this)
        DeviceLockBridge.attach(this)
        val graph = (application as DayloApplication).graph
        // After a rotation the same share would come again; it was handled the first time.
        if (savedInstanceState == null) readShare(intent)
        setContent {
            DayloApp(
                graph,
                showDeveloperTools = BuildConfig.DEBUG,
                shares = shares,
                onShareHandled = { shares.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readShare(intent)
    }

    private fun readShare(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type?.startsWith("text/") != true) return
        val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
        val subject = intent.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString()
        if (text.isNotBlank() || !subject.isNullOrBlank()) shares.value = SharedText(text, subject)
    }

    override fun onDestroy() {
        NotificationPermissionBridge.detach(this)
        DeviceLockBridge.detach(this)
        super.onDestroy()
    }
}
