package app.daylo.android

import android.app.Application
import app.daylo.shared.di.AppGraph
import app.daylo.shared.di.createAndroidAppGraph

class DayloApplication : Application() {
    /** The one dependency graph for the app's whole life. */
    val graph: AppGraph by lazy { createAndroidAppGraph(this) }
}
