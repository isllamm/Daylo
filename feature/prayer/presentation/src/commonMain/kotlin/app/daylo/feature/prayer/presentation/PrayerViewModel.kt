package app.daylo.feature.prayer.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.rules.PrayerTimeCalculator
import app.daylo.feature.prayer.domain.usecase.GetPrayerAlarmStatusUseCase
import app.daylo.feature.prayer.domain.usecase.ObservePrayerDayUseCase
import app.daylo.feature.prayer.domain.usecase.ObservePrayerSettingsUseCase
import app.daylo.feature.prayer.domain.usecase.SetPrayerAlertModeUseCase
import app.daylo.feature.prayer.domain.usecase.ShowAlarmVolumeSliderUseCase
import app.daylo.feature.prayer.domain.usecase.StopPrayerAlarmUseCase
import app.daylo.feature.prayer.domain.usecase.TestPrayerAlertUseCase
import app.daylo.feature.prayer.domain.usecase.TogglePrayerPrayedUseCase
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant

class PrayerStore(
    private val clock: AppClock,
    private val observePrayerDay: ObservePrayerDayUseCase,
    private val observeSettings: ObservePrayerSettingsUseCase,
    private val togglePrayed: TogglePrayerPrayedUseCase,
    private val setAlertMode: SetPrayerAlertModeUseCase,
    private val getAlarmStatus: GetPrayerAlarmStatusUseCase,
    private val showAlarmVolume: ShowAlarmVolumeSliderUseCase,
    private val testPrayerAlert: TestPrayerAlertUseCase,
    private val stopPrayerAlarm: StopPrayerAlarmUseCase,
) : BaseUdfStore<PrayerState, PrayerIntent, PrayerEffect>(PrayerState()) {

    private val selectedDate = MutableStateFlow(clock.today())

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onStart(scope: CoroutineScope) {
        selectedDate
            .flatMapLatest { date -> observePrayerDay(date) }
            .onEach { summary ->
                val today = clock.today()
                reduce {
                    copy(
                        loading = false,
                        selectedDate = summary.date,
                        isToday = summary.date == today,
                        summary = summary,
                    )
                }
                updateCountdown()
            }
            .launchIn(scope)

        observeSettings()
            .onEach { settings ->
                reduce { copy(settings = settings) }
                updateCountdown()
            }
            .launchIn(scope)

        scope.launch {
            while (true) {
                updateCountdown()
                delay(1.seconds)
            }
        }

        onIntent(PrayerIntent.Refresh)
    }

    override suspend fun handle(intent: PrayerIntent) {
        when (intent) {
            PrayerIntent.Refresh -> {
                val today = clock.today()
                val current = state.value.selectedDate
                if (current == null) {
                    selectedDate.value = today
                }
                reduce {
                    copy(
                        alarmStatus = getAlarmStatus(),
                        isToday = (current ?: today) == today,
                    )
                }
                updateCountdown()
            }
            PrayerIntent.PreviousDay -> selectedDate.value = selectedDate.value.minus(1, DateTimeUnit.DAY)
            PrayerIntent.NextDay -> selectedDate.value = selectedDate.value.plus(1, DateTimeUnit.DAY)
            PrayerIntent.GoToday -> selectedDate.value = clock.today()
            is PrayerIntent.TogglePrayed -> {
                val summary = state.value.summary ?: return
                val slot = summary.slots.firstOrNull { it.prayer == intent.prayer } ?: return
                if (!slot.prayer.isObligatory) return
                val next = !slot.prayed
                togglePrayed(summary.date, intent.prayer, next)
                send(PrayerEffect.PrayedToggled(intent.prayer, next))
            }
            is PrayerIntent.CycleAlertMode -> {
                val current = state.value.settings.alertModeFor(intent.prayer)
                val next = when (current) {
                    PrayerAlertMode.AlarmBypassSilent -> PrayerAlertMode.Normal
                    PrayerAlertMode.Normal -> PrayerAlertMode.Off
                    PrayerAlertMode.Off -> PrayerAlertMode.AlarmBypassSilent
                }
                setAlertMode(intent.prayer, next)
                send(PrayerEffect.AlertModeChanged(intent.prayer, next))
            }
            PrayerIntent.OpenSettings -> send(PrayerEffect.OpenSettings)
            PrayerIntent.OpenAlarmVolume -> {
                showAlarmVolume()
                reduce { copy(alarmStatus = getAlarmStatus()) }
            }
            is PrayerIntent.TestTakbeer -> {
                testPrayerAlert(
                    title = intent.title,
                    body = intent.body,
                    stopLabel = intent.stopLabel,
                    sound = state.value.settings.sound,
                )
                reduce { copy(testingAlert = true, alarmStatus = getAlarmStatus()) }
                send(PrayerEffect.TestAlertStarted)
            }
            PrayerIntent.StopAlert -> {
                stopPrayerAlarm()
                reduce { copy(testingAlert = false) }
            }
            is PrayerIntent.SelectAdhkarCollection -> reduce {
                copy(adhkarCollection = intent.collection, adhkarIndex = 0, adhkarCount = 0)
            }
            PrayerIntent.TapDhikr -> {
                val items = state.value.adhkarItems
                val current = state.value.currentDhikr
                val nextCount = state.value.adhkarCount + 1
                if (nextCount >= current.targetCount) {
                    val nextIdx = if (state.value.adhkarIndex + 1 < items.size) state.value.adhkarIndex + 1 else 0
                    reduce {
                        copy(
                            adhkarIndex = nextIdx,
                            adhkarCount = 0,
                            adhkarPopToggle = !adhkarPopToggle,
                        )
                    }
                } else {
                    reduce { copy(adhkarCount = nextCount, adhkarPopToggle = !adhkarPopToggle) }
                }
            }
            PrayerIntent.NextDhikr -> {
                val items = state.value.adhkarItems
                val nextIdx = if (state.value.adhkarIndex + 1 < items.size) state.value.adhkarIndex + 1 else 0
                reduce { copy(adhkarIndex = nextIdx, adhkarCount = 0) }
            }
            PrayerIntent.PrevDhikr -> {
                val items = state.value.adhkarItems
                val prevIdx = if (state.value.adhkarIndex - 1 >= 0) state.value.adhkarIndex - 1 else (items.size - 1).coerceAtLeast(0)
                reduce { copy(adhkarIndex = prevIdx, adhkarCount = 0) }
            }
            PrayerIntent.ResetDhikr -> reduce { copy(adhkarCount = 0) }
        }
    }

    private fun updateCountdown() {
        val now = clock.now()
        val zone = clock.timeZone()
        val settings = state.value.settings
        val next = PrayerTimeCalculator.nextPrayer(now, zone, settings)
        val target = LocalDateTime(next.date, next.time).toInstant(zone)
        val remainingSeconds = (target - now).inWholeSeconds.coerceAtLeast(0L)
        val hours = (remainingSeconds / 3600L).toInt()
        val minutes = ((remainingSeconds % 3600L) / 60L).toInt()
        val seconds = (remainingSeconds % 60L).toInt()
        if (hours != state.value.countdownHours ||
            minutes != state.value.countdownMinutes ||
            seconds != state.value.countdownSeconds
        ) {
            reduce {
                copy(
                    countdownHours = hours,
                    countdownMinutes = minutes,
                    countdownSeconds = seconds,
                )
            }
        }
    }
}

class PrayerViewModel(store: PrayerStore) :
    UdfViewModel<PrayerState, PrayerIntent, PrayerEffect>(store)
