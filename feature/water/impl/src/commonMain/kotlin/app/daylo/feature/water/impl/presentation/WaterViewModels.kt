package app.daylo.feature.water.impl.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.localNow
import app.daylo.core.reminders.NotificationAccess
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.water.impl.domain.WaterRepository
import app.daylo.feature.water.impl.domain.WaterSettings
import app.daylo.feature.water.impl.domain.rangeOf
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime

data class WaterState(
    val loading: Boolean = true,
    val totalMl: Int = 0,
    val goalMl: Int = WaterSettings().goalMl,
    val entries: List<WaterItem> = emptyList(),
    val settings: WaterSettings = WaterSettings(),
) {
    val progress: Float get() = if (goalMl <= 0) 0f else (totalMl.toFloat() / goalMl).coerceIn(0f, 1f)
}

data class WaterItem(val id: Long, val amountMl: Int, val time: LocalTime)

sealed interface WaterIntent {
    data object Refresh : WaterIntent
    data class Add(val amountMl: Int) : WaterIntent
    data class Remove(val id: Long) : WaterIntent
    data object OpenSettings : WaterIntent
}

sealed interface WaterEffect {
    data object OpenSettings : WaterEffect
    data class Added(val amountMl: Int) : WaterEffect
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class WaterViewModel(
    private val repository: WaterRepository,
    private val clock: AppClock,
) : MviViewModel<WaterState, WaterIntent, WaterEffect>(WaterState()) {

    /** Bumped when the day changes, so a new day starts with an empty glass. */
    private val tick = MutableStateFlow(0)
    private var lastDay = clock.localNow().date

    init {
        observe()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observe() {
        viewModelScope.launch {
            tick.flatMapLatest {
                val range = clock.rangeOf(clock.localNow().date)
                combine(repository.observeEntries(range.start, range.end), repository.settings) { entries, settings ->
                    WaterState(
                        loading = false,
                        totalMl = entries.sumOf { it.amountMl },
                        goalMl = settings.goalMl,
                        entries = entries.map { WaterItem(it.id, it.amountMl, it.at.toLocalDateTime(clock.timeZone()).time) },
                        settings = settings,
                    )
                }
            }.collect { next -> reduce { next } }
        }
    }

    override suspend fun handle(intent: WaterIntent) {
        when (intent) {
            WaterIntent.Refresh -> {
                // Only start over when the day changed; otherwise the flows are already live.
                val today = clock.localNow().date
                if (today != lastDay) {
                    lastDay = today
                    tick.value++
                }
            }
            is WaterIntent.Add -> {
                repository.add(intent.amountMl, clock.now())
                send(WaterEffect.Added(intent.amountMl))
            }
            is WaterIntent.Remove -> repository.delete(intent.id)
            WaterIntent.OpenSettings -> send(WaterEffect.OpenSettings)
        }
    }
}

data class WaterSettingsState(
    val loading: Boolean = true,
    val settings: WaterSettings = WaterSettings(),
    val expandedTime: WaterTime? = null,
    /** Reminders are on but the phone blocks notifications. */
    val notificationsBlocked: Boolean = false,
)

enum class WaterTime { From, Until }

sealed interface WaterSettingsIntent {
    data class Goal(val ml: Int) : WaterSettingsIntent
    data class Reminders(val on: Boolean) : WaterSettingsIntent
    data class Every(val minutes: Int) : WaterSettingsIntent
    data class Expand(val time: WaterTime?) : WaterSettingsIntent
    data class From(val time: LocalTime) : WaterSettingsIntent
    data class Until(val time: LocalTime) : WaterSettingsIntent
    data object Back : WaterSettingsIntent
}

sealed interface WaterSettingsEffect {
    data object Back : WaterSettingsEffect
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class WaterSettingsViewModel(
    private val repository: WaterRepository,
    private val notifications: NotificationAccess,
) : MviViewModel<WaterSettingsState, WaterSettingsIntent, WaterSettingsEffect>(WaterSettingsState()) {

    init {
        viewModelScope.launch {
            repository.settings.collect { settings -> reduce { copy(loading = false, settings = settings) } }
        }
        viewModelScope.launch {
            val blocked = !notifications.isAllowed()
            reduce { copy(notificationsBlocked = blocked) }
        }
    }

    override suspend fun handle(intent: WaterSettingsIntent) {
        when (intent) {
            is WaterSettingsIntent.Goal -> repository.updateSettings {
                it.copy(goalMl = intent.ml.coerceIn(WaterSettings.GOAL_RANGE))
            }
            is WaterSettingsIntent.Reminders -> {
                repository.updateSettings { it.copy(remindersOn = intent.on) }
                if (intent.on) {
                    val allowed = notifications.request(openSettingsIfBlocked = false)
                    reduce { copy(notificationsBlocked = !allowed) }
                }
            }
            is WaterSettingsIntent.Every -> repository.updateSettings { it.copy(everyMinutes = intent.minutes) }
            is WaterSettingsIntent.Expand -> reduce { copy(expandedTime = intent.time) }
            // "Until" never comes before "From": the other end moves along.
            is WaterSettingsIntent.From -> repository.updateSettings {
                it.copy(from = intent.time, until = maxOf(it.until, intent.time))
            }
            is WaterSettingsIntent.Until -> repository.updateSettings {
                it.copy(until = intent.time, from = minOf(it.from, intent.time))
            }
            WaterSettingsIntent.Back -> send(WaterSettingsEffect.Back)
        }
    }
}
