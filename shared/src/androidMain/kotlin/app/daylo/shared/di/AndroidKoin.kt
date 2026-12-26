package app.daylo.shared.di

import android.content.Context
import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.ui.AppText
import app.daylo.shared.widget.CoreWidgetSources
import app.daylo.shared.widget.TodaySummarySource
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class AndroidAppServices(
    val reminderEngine: ReminderEngine,
    val todaySummary: TodaySummarySource,
    val coreWidgets: CoreWidgetSources,
    val appText: AppText,
)

/** Starts the global Koin container once for Android and exposes process-level services. */
fun initAndroidKoin(context: Context, defaultAiApiKey: String? = null): AndroidAppServices {
    val koin = GlobalContext.getOrNull() ?: startKoin {
        androidContext(context.applicationContext)
        modules(appModules(defaultAiApiKey = defaultAiApiKey))
    }.koin
    return AndroidAppServices(
        reminderEngine = koin.get(),
        todaySummary = koin.get(),
        coreWidgets = koin.get(),
        appText = koin.get(),
    )
}
