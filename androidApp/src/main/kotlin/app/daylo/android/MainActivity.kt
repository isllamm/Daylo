package app.daylo.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.daylo.core.backup.android.BackupFilesBridge
import app.daylo.core.reminders.android.NotificationPermissionBridge
import app.daylo.shared.DayloApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Must be set up before the screen starts, so the app can ask for notification permission later.
        NotificationPermissionBridge.attach(this)
        // Same for the "save as" and "open" screens used by backups.
        BackupFilesBridge.attach(this)
        val graph = (application as DayloApplication).graph
        setContent {
            DayloApp(graph, showDeveloperTools = BuildConfig.DEBUG)
        }
    }

    override fun onDestroy() {
        NotificationPermissionBridge.detach(this)
        super.onDestroy()
    }
}
