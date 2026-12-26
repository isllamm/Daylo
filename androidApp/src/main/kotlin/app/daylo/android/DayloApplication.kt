package app.daylo.android

import android.app.Application
import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.reminders.android.ReminderHost
import app.daylo.core.ui.AppText
import app.daylo.shared.di.AndroidAppServices
import app.daylo.shared.di.initAndroidKoin
import app.daylo.shared.widget.CoreWidgetSources
import app.daylo.shared.widget.DayloWidgets
import app.daylo.shared.widget.TodaySummarySource
import app.daylo.shared.widget.WidgetHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class DayloApplication : Application(), ReminderHost, WidgetHost {
    /** The app's dependency container for the whole process. */
    private val services: AndroidAppServices by lazy {
        initAndroidKoin(
            context = this,
            defaultAiApiKey = BuildConfig.DEFAULT_GEMINI_API_KEY.ifBlank { null },
        )
    }

    /** Lives as long as the app process; the reminder engine watches the data in it. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val reminderEngine: ReminderEngine get() = services.reminderEngine
    override val todaySummary: TodaySummarySource get() = services.todaySummary
    override val coreWidgets: CoreWidgetSources get() = services.coreWidgets
    override val appText: AppText get() = services.appText

    override fun onCreate() {
        super.onCreate()
        // Also runs when only an alarm or the phone's restart woke the app, so reminders are planned again.
        reminderEngine.start(appScope)
        // All 6 home-screen widgets follow live data changes automatically.
        DayloWidgets.keepUpdated(this, this, appScope)
    }
}
