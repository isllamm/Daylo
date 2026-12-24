package app.daylo.feature.rituals.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.rituals.domain.usecase.AddDailyTaskUseCase
import app.daylo.feature.rituals.domain.usecase.AddHabitUseCase
import app.daylo.feature.rituals.domain.usecase.CarryOverUnfinishedTasksUseCase
import app.daylo.feature.rituals.domain.usecase.DeleteDailyTaskUseCase
import app.daylo.feature.rituals.domain.usecase.DeleteHabitUseCase
import app.daylo.feature.rituals.domain.usecase.ObserveDailyTasksUseCase
import app.daylo.feature.rituals.domain.usecase.ObserveFocusMinutesUseCase
import app.daylo.feature.rituals.domain.usecase.ObserveFocusSessionsUseCase
import app.daylo.feature.rituals.domain.usecase.ObserveHabitsProgressUseCase
import app.daylo.feature.rituals.domain.usecase.ObserveUnfinishedTasksUseCase
import app.daylo.feature.rituals.domain.usecase.RecordFocusSessionUseCase
import app.daylo.feature.rituals.domain.usecase.ToggleDailyTaskUseCase
import app.daylo.feature.rituals.domain.usecase.ToggleHabitTodayUseCase
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus

class RitualsStore(
    private val clock: AppClock,
    private val observeTasks: ObserveDailyTasksUseCase,
    private val observeUnfinished: ObserveUnfinishedTasksUseCase,
    private val addTask: AddDailyTaskUseCase,
    private val toggleTask: ToggleDailyTaskUseCase,
    private val carryOver: CarryOverUnfinishedTasksUseCase,
    private val deleteTask: DeleteDailyTaskUseCase,
    private val observeHabits: ObserveHabitsProgressUseCase,
    private val addHabit: AddHabitUseCase,
    private val toggleHabit: ToggleHabitTodayUseCase,
    private val deleteHabit: DeleteHabitUseCase,
    private val observeFocusSessions: ObserveFocusSessionsUseCase,
    private val observeFocusMinutes: ObserveFocusMinutesUseCase,
    private val recordFocus: RecordFocusSessionUseCase,
) : BaseUdfStore<RitualsState, RitualsIntent, RitualsEffect>(RitualsState()) {

    private var timerJob: Job? = null
    private var attachedScope: CoroutineScope? = null

    override fun onStart(scope: CoroutineScope) {
        attachedScope = scope
        val today = clock.today()
        val weekStart = today.minus(6, DateTimeUnit.DAY)

        observeTasks(today)
            .onEach { tasks -> reduce { copy(loading = false, tasks = tasks) } }
            .launchIn(scope)

        observeUnfinished(today)
            .onEach { list -> reduce { copy(unfinishedYesterdayCount = list.size) } }
            .launchIn(scope)

        observeHabits(today)
            .onEach { habits -> reduce { copy(habits = habits) } }
            .launchIn(scope)

        observeFocusMinutes(today, today)
            .onEach { mins -> reduce { copy(focusMinutesToday = mins) } }
            .launchIn(scope)

        observeFocusMinutes(weekStart, today)
            .onEach { mins -> reduce { copy(focusMinutesThisWeek = mins) } }
            .launchIn(scope)

        observeFocusSessions(weekStart, today)
            .onEach { list -> reduce { copy(recentFocus = list.take(5)) } }
            .launchIn(scope)
    }

    override suspend fun handle(intent: RitualsIntent) {
        val today = clock.today()
        when (intent) {
            is RitualsIntent.NewTaskTitleChanged -> reduce { copy(newTaskTitle = intent.value) }
            RitualsIntent.AddTask -> {
                val title = state.value.newTaskTitle.trim()
                if (title.isEmpty()) return
                addTask(title, today)
                reduce { copy(newTaskTitle = "") }
                send(RitualsEffect.TaskAdded)
            }
            is RitualsIntent.ToggleTask -> toggleTask(intent.id, intent.done)
            is RitualsIntent.DeleteTask -> deleteTask(intent.id)
            RitualsIntent.CarryOverUnfinished -> carryOver(today, today)

            is RitualsIntent.NewHabitNameChanged -> reduce { copy(newHabitName = intent.value) }
            is RitualsIntent.NewHabitTargetChanged -> reduce { copy(newHabitTarget = intent.value.coerceIn(1, 7)) }
            RitualsIntent.AddHabit -> {
                val name = state.value.newHabitName.trim()
                if (name.isEmpty()) return
                addHabit(name, state.value.newHabitTarget)
                reduce { copy(newHabitName = "") }
                send(RitualsEffect.HabitAdded)
            }
            is RitualsIntent.ToggleHabitToday -> toggleHabit(intent.habitId, today, intent.done)
            is RitualsIntent.DeleteHabit -> deleteHabit(intent.id)

            is RitualsIntent.SelectFocusPreset -> {
                stopTimer()
                val clamped = intent.minutes.coerceIn(5, 120)
                reduce { copy(focusPresetMinutes = clamped, focusRemainingSeconds = clamped * 60, focusRunning = false) }
            }
            is RitualsIntent.FocusLabelChanged -> reduce { copy(focusLabel = intent.value) }
            RitualsIntent.ToggleFocusTimer -> {
                if (state.value.focusRunning) {
                    stopTimer()
                    reduce { copy(focusRunning = false) }
                } else {
                    startTimer()
                }
            }
            RitualsIntent.ResetFocusTimer -> {
                stopTimer()
                reduce { copy(focusRemainingSeconds = state.value.focusPresetMinutes * 60, focusRunning = false) }
            }
            RitualsIntent.CompleteFocusNow -> finishFocus()
        }
    }

    private fun startTimer() {
        val scope = attachedScope ?: return
        stopTimer()
        if (state.value.focusRemainingSeconds <= 0) {
            reduce { copy(focusRemainingSeconds = focusPresetMinutes * 60) }
        }
        reduce { copy(focusRunning = true) }
        timerJob = scope.launch {
            while (state.value.focusRunning && state.value.focusRemainingSeconds > 0) {
                delay(1.seconds)
                val next = (state.value.focusRemainingSeconds - 1).coerceAtLeast(0)
                reduce { copy(focusRemainingSeconds = next) }
                if (next == 0) {
                    finishFocus()
                }
            }
        }
    }

    private suspend fun finishFocus() {
        stopTimer()
        val minutes = state.value.focusPresetMinutes
        val label = state.value.focusLabel.trim()
        recordFocus(label, minutes, clock.today())
        reduce {
            copy(
                focusRunning = false,
                focusRemainingSeconds = focusPresetMinutes * 60,
                focusLabel = "",
            )
        }
        send(RitualsEffect.FocusCompleted)
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }
}

class RitualsViewModel(store: RitualsStore) :
    UdfViewModel<RitualsState, RitualsIntent, RitualsEffect>(store)
