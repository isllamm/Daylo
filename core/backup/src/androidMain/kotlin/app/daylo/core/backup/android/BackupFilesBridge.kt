package app.daylo.core.backup.android

import androidx.activity.ComponentActivity
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.init

/** The "save as" and "open" screens start from the open activity. Call [attach] in onCreate, before the screen starts. */
object BackupFilesBridge {
    fun attach(activity: ComponentActivity) {
        FileKit.init(activity)
    }
}
