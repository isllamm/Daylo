package app.daylo.shared

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Called from Swift (ContentView). [isDebug] turns on the developer tools in Settings. */
@Suppress("FunctionName", "unused")
fun MainViewController(isDebug: Boolean): UIViewController =
    ComposeUIViewController { DayloApp(DayloIos.graph, showDeveloperTools = isDebug) }
