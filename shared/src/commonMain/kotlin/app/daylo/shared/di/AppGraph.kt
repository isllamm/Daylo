package app.daylo.shared.di

import androidx.lifecycle.ViewModel
import app.daylo.core.common.settings.SettingsRepository
import app.daylo.core.lock.AppLock
import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.ui.AppText
import app.daylo.shared.widget.TodaySummarySource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import kotlin.reflect.KClass

/**
 * What the app needs from the dependency graph. Each platform makes the real graph
 * (AndroidAppGraph, IosAppGraph) because only there are all modules and platform bindings visible.
 */
interface AppGraph : ViewModelGraph {
    val settingsRepository: SettingsRepository

    /** Plans the phone's notifications; the platform code starts it and calls it from notifications. */
    val reminderEngine: ReminderEngine

    /** Covers the app until you unlock it, when App lock is on. */
    val appLock: AppLock

    /** For the home-screen widget. */
    val todaySummary: TodaySummarySource
    val appText: AppText
}

/** Builds any ViewModel that a feature put into the graph with @ViewModelKey. */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class DayloViewModelFactory(
    override val viewModelProviders: Map<KClass<out ViewModel>, () -> ViewModel>,
    override val assistedFactoryProviders: Map<KClass<out ViewModel>, () -> ViewModelAssistedFactory>,
    override val manualAssistedFactoryProviders: Map<KClass<out ManualViewModelAssistedFactory>, () -> ManualViewModelAssistedFactory>,
) : MetroViewModelFactory()
