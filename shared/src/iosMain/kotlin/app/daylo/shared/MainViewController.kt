package app.daylo.shared

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Called from Swift (ContentView). [isDebug] turns on the developer tools in Settings. */
@Suppress("FunctionName", "unused")
fun MainViewController(isDebug: Boolean): UIViewController {
    DayloIos.koin
    return ComposeUIViewController { DayloApp(showDeveloperTools = isDebug) }
}
