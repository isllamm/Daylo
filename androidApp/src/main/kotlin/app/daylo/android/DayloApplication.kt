package app.daylo.android

import android.app.Application
import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.reminders.android.ReminderHost
import app.daylo.shared.di.AppGraph
import app.daylo.shared.di.createAndroidAppGraph
import app.daylo.shared.widget.TodayWidget
import app.daylo.shared.widget.WidgetHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class DayloApplication : Application(), ReminderHost, WidgetHost {
    /** The one dependency graph for the app's whole life. */
    override val graph: AppGraph by lazy { createAndroidAppGraph(this) }

    /** Lives as long as the app process; the reminder engine watches the data in it. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val reminderEngine: ReminderEngine get() = graph.reminderEngine

    override fun onCreate() {
        super.onCreate()
        // Also runs when only an alarm or the phone's restart woke the app, so reminders are planned again.
        reminderEngine.start(appScope)
        // The home-screen widget follows doses, water and bills as they change.
        TodayWidget.keepUpdated(this, graph, appScope)
    }
}
