package app.daylo.feature.water.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.localNow
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.water.domain.rules.rangeOf
import app.daylo.feature.water.domain.usecase.AddWaterUseCase
import app.daylo.feature.water.domain.usecase.CheckWaterNotificationsUseCase
import app.daylo.feature.water.domain.usecase.DeleteWaterEntryUseCase
import app.daylo.feature.water.domain.usecase.ObserveWaterEntriesUseCase
import app.daylo.feature.water.domain.usecase.ObserveWaterSettingsUseCase
import app.daylo.feature.water.domain.usecase.RequestWaterNotificationsUseCase
import app.daylo.feature.water.domain.usecase.UpdateWaterSettingsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime

class WaterStore(
    private val observeEntries: ObserveWaterEntriesUseCase,
    private val observeSettings: ObserveWaterSettingsUseCase,
    private val addWater: AddWaterUseCase,
    private val deleteEntry: DeleteWaterEntryUseCase,
    private val clock: AppClock,
) : BaseUdfStore<WaterState, WaterIntent, WaterEffect>(WaterState()) {

    /** Bumped when the day changes, so a new day starts with an empty glass. */
    private val tick = MutableStateFlow(0)
    private var lastDay = clock.localNow().date

    override fun onStart(scope: CoroutineScope) {
        observe(scope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observe(scope: CoroutineScope) {
        scope.launch {
            tick.flatMapLatest {
                val range = clock.rangeOf(clock.localNow().date)
                combine(observeEntries(range.start, range.end), observeSettings()) { entries, settings ->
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
                addWater(intent.amountMl)
                send(WaterEffect.Added(intent.amountMl))
            }
            is WaterIntent.Remove -> deleteEntry(intent.id)
            WaterIntent.OpenSettings -> send(WaterEffect.OpenSettings)
        }
    }
}

class WaterViewModel(store: WaterStore) :
    UdfViewModel<WaterState, WaterIntent, WaterEffect>(store)

class WaterSettingsStore(
    private val observeSettings: ObserveWaterSettingsUseCase,
    private val updateSettings: UpdateWaterSettingsUseCase,
    private val checkNotifications: CheckWaterNotificationsUseCase,
    private val requestNotifications: RequestWaterNotificationsUseCase,
) : BaseUdfStore<WaterSettingsState, WaterSettingsIntent, WaterSettingsEffect>(WaterSettingsState()) {

    override fun onStart(scope: CoroutineScope) {
        scope.launch {
            observeSettings().collect { settings -> reduce { copy(loading = false, settings = settings) } }
        }
        scope.launch {
            val blocked = !checkNotifications()
            reduce { copy(notificationsBlocked = blocked) }
        }
    }

    override suspend fun handle(intent: WaterSettingsIntent) {
        when (intent) {
            is WaterSettingsIntent.Goal -> updateSettings.setGoal(intent.ml)
            is WaterSettingsIntent.Reminders -> {
                updateSettings.setReminders(intent.on)
                if (intent.on) {
                    val allowed = requestNotifications(openSettingsIfBlocked = false)
                    reduce { copy(notificationsBlocked = !allowed) }
                }
            }
            is WaterSettingsIntent.Every -> updateSettings.setInterval(intent.minutes)
            is WaterSettingsIntent.Expand -> reduce { copy(expandedTime = intent.time) }
            is WaterSettingsIntent.From -> updateSettings.setFromTime(intent.time)
            is WaterSettingsIntent.Until -> updateSettings.setUntilTime(intent.time)
            WaterSettingsIntent.Back -> send(WaterSettingsEffect.Back)
        }
    }
}

class WaterSettingsViewModel(store: WaterSettingsStore) :
    UdfViewModel<WaterSettingsState, WaterSettingsIntent, WaterSettingsEffect>(store)
