package app.daylo.feature.prayer.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.localNow
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AdhkarCollection
import app.daylo.feature.prayer.domain.model.AdhkarDayProgress
import app.daylo.feature.prayer.domain.model.PrayerAlertMode
import app.daylo.feature.prayer.domain.rules.AdhkarScheduler
import app.daylo.feature.prayer.domain.rules.PrayerTimeCalculator
import app.daylo.feature.prayer.domain.usecase.CompleteAdhkarUseCase
import app.daylo.feature.prayer.domain.usecase.GetPrayerAlarmStatusUseCase
import app.daylo.feature.prayer.domain.usecase.ObserveAdhkarProgressUseCase
import app.daylo.feature.prayer.domain.usecase.ObservePrayerDayUseCase
import app.daylo.feature.prayer.domain.usecase.ObservePrayerSettingsUseCase
import app.daylo.feature.prayer.domain.usecase.ReopenAdhkarUseCase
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
import kotlinx.coroutines.flow.combine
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
    private val observeAdhkarProgress: ObserveAdhkarProgressUseCase,
    private val completeAdhkar: CompleteAdhkarUseCase,
    private val reopenAdhkar: ReopenAdhkarUseCase,
) : BaseUdfStore<PrayerState, PrayerIntent, PrayerEffect>(PrayerState()) {

    private val selectedDate = MutableStateFlow(clock.today())
    private val todayDate = MutableStateFlow(clock.today())
    private var latestTodaySummary: PrayerDaySummary? = null
    private var latestAdhkarProgress: AdhkarDayProgress? = null
    private var focusedPostPrayer: PrayerName? = null
    private var userSelectedCollection: Boolean = false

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

        todayDate
            .flatMapLatest { today ->
                combine(observePrayerDay(today), observeAdhkarProgress(today)) { todaySummary, progress ->
                    todaySummary to progress
                }
            }
            .onEach { (todaySummary, progress) ->
                latestTodaySummary = todaySummary
                latestAdhkarProgress = progress
                applyAdhkarAvailability(todaySummary, progress)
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
                val nowDate = clock.today()
                if (todayDate.value != nowDate) {
                    todayDate.value = nowDate
                    focusedPostPrayer = null
                    userSelectedCollection = false
                }
                updateCountdown()
                val summary = latestTodaySummary
                val progress = latestAdhkarProgress
                if (summary != null && progress != null) {
                    applyAdhkarAvailability(summary, progress)
                }
                delay(1.seconds)
            }
        }

        onIntent(PrayerIntent.Refresh)
    }

    override suspend fun handle(intent: PrayerIntent) {
        when (intent) {
            PrayerIntent.Refresh -> {
                val today = clock.today()
                if (todayDate.value != today) {
                    todayDate.value = today
                    focusedPostPrayer = null
                    userSelectedCollection = false
                }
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
                val summary = latestTodaySummary
                val progress = latestAdhkarProgress
                if (summary != null && progress != null) {
                    applyAdhkarAvailability(summary, progress)
                }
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
                if (summary.date == clock.today() && next) {
                    val donePost = latestAdhkarProgress?.completedPostPrayers.orEmpty()
                    if (intent.prayer !in donePost) {
                        focusedPostPrayer = intent.prayer
                        userSelectedCollection = false
                        reduce {
                            copy(
                                adhkarCollection = AdhkarCollection.PostPrayer,
                                pendingPostPrayer = intent.prayer,
                                adhkarIndex = 0,
                                adhkarCount = 0,
                            )
                        }
                    }
                }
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
            is PrayerIntent.SelectAdhkarCollection -> {
                userSelectedCollection = true
                reduce {
                    copy(adhkarCollection = intent.collection, adhkarIndex = 0, adhkarCount = 0)
                }
            }
            PrayerIntent.TapDhikr -> {
                val collection = state.value.adhkarCollection ?: return
                val current = state.value.currentDhikr ?: return
                val items = state.value.adhkarItems
                val nextCount = state.value.adhkarCount + 1
                if (nextCount >= current.targetCount) {
                    if (state.value.adhkarIndex + 1 < items.size) {
                        reduce {
                            copy(
                                adhkarIndex = state.value.adhkarIndex + 1,
                                adhkarCount = 0,
                                adhkarPopToggle = !adhkarPopToggle,
                            )
                        }
                    } else {
                        finishCollection(collection)
                    }
                } else {
                    reduce { copy(adhkarCount = nextCount, adhkarPopToggle = !adhkarPopToggle) }
                }
            }
            PrayerIntent.NextDhikr -> {
                val items = state.value.adhkarItems
                if (items.isEmpty()) return
                val nextIdx = if (state.value.adhkarIndex + 1 < items.size) state.value.adhkarIndex + 1 else 0
                reduce { copy(adhkarIndex = nextIdx, adhkarCount = 0) }
            }
            PrayerIntent.PrevDhikr -> {
                val items = state.value.adhkarItems
                if (items.isEmpty()) return
                val prevIdx = if (state.value.adhkarIndex - 1 >= 0) state.value.adhkarIndex - 1 else (items.size - 1).coerceAtLeast(0)
                reduce { copy(adhkarIndex = prevIdx, adhkarCount = 0) }
            }
            PrayerIntent.ResetDhikr -> reduce { copy(adhkarCount = 0) }
            PrayerIntent.CompleteCurrentAdhkar -> {
                val collection = state.value.adhkarCollection ?: return
                finishCollection(collection)
            }
            is PrayerIntent.ReopenAdhkar -> {
                val today = clock.today()
                reopenAdhkar(today, intent.collection, intent.prayer)
                if (intent.collection == AdhkarCollection.PostPrayer && intent.prayer != null) {
                    focusedPostPrayer = intent.prayer
                }
                userSelectedCollection = true
                reduce {
                    copy(
                        adhkarCollection = intent.collection,
                        pendingPostPrayer = if (intent.collection == AdhkarCollection.PostPrayer && intent.prayer != null) {
                            intent.prayer
                        } else {
                            pendingPostPrayer
                        },
                        adhkarIndex = 0,
                        adhkarCount = 0,
                    )
                }
            }
        }
    }

    private suspend fun finishCollection(collection: AdhkarCollection) {
        val prayer = if (collection == AdhkarCollection.PostPrayer) state.value.pendingPostPrayer else null
        completeAdhkar(clock.today(), collection, prayer)
        if (prayer != null && prayer == focusedPostPrayer) {
            focusedPostPrayer = null
        }
        userSelectedCollection = false
        reduce {
            copy(
                adhkarIndex = 0,
                adhkarCount = 0,
                adhkarPopToggle = !adhkarPopToggle,
            )
        }
        send(PrayerEffect.AdhkarCompleted(collection, prayer))
    }

    private fun applyAdhkarAvailability(summary: PrayerDaySummary, progress: AdhkarDayProgress) {
        val availability = AdhkarScheduler.evaluate(
            summary = summary,
            nowTime = clock.localNow().time,
            progress = progress,
            focusedPostPrayer = focusedPostPrayer,
        )
        val current = state.value
        val activeStillValid = current.adhkarCollection != null && current.adhkarCollection in availability.visibleCollections
        val nextCollection = if (activeStillValid && userSelectedCollection) {
            current.adhkarCollection
        } else if (activeStillValid && current.adhkarCollection == availability.recommended) {
            current.adhkarCollection
        } else {
            availability.recommended
        }
        val collectionChanged = nextCollection != current.adhkarCollection ||
            (nextCollection == AdhkarCollection.PostPrayer && availability.pendingPostPrayer != current.pendingPostPrayer)
        if (progress != current.adhkarProgress ||
            availability.visibleCollections != current.visibleAdhkarCollections ||
            availability.pendingPostPrayer != current.pendingPostPrayer ||
            collectionChanged
        ) {
            reduce {
                copy(
                    adhkarProgress = progress,
                    visibleAdhkarCollections = availability.visibleCollections,
                    pendingPostPrayer = availability.pendingPostPrayer,
                    adhkarCollection = nextCollection,
                    adhkarIndex = if (collectionChanged) 0 else adhkarIndex,
                    adhkarCount = if (collectionChanged) 0 else adhkarCount,
                )
            }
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
