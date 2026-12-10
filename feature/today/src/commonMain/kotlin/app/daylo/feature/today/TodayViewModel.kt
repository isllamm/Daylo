package app.daylo.feature.today

import androidx.lifecycle.ViewModel
import app.daylo.core.common.AppClock
import app.daylo.core.common.localNow
import app.daylo.core.ui.MviViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class TodayViewModel(
    private val clock: AppClock,
) : MviViewModel<TodayState, TodayIntent, TodayEffect>(TodayState()) {

    init {
        onIntent(TodayIntent.Refresh)
    }

    override suspend fun handle(intent: TodayIntent) {
        when (intent) {
            TodayIntent.Refresh -> {
                val now = clock.localNow()
                reduce { copy(greeting = Greeting.forHour(now.hour), date = now.date) }
            }
            TodayIntent.OpenSettings -> send(TodayEffect.OpenSettings)
        }
    }
}
