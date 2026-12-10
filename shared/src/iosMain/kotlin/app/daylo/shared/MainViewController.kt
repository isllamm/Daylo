package app.daylo.shared

import androidx.compose.ui.window.ComposeUIViewController
import app.daylo.shared.di.IosAppGraph
import dev.zacsweers.metro.createGraph
import platform.UIKit.UIViewController

private val graph: IosAppGraph by lazy { createGraph<IosAppGraph>() }

/** Called from Swift (ContentView). [isDebug] turns on the developer tools in Settings. */
@Suppress("FunctionName", "unused")
fun MainViewController(isDebug: Boolean): UIViewController =
    ComposeUIViewController { DayloApp(graph, showDeveloperTools = isDebug) }
