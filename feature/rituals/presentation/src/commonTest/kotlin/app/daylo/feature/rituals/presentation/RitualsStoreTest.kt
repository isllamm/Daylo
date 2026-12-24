package app.daylo.feature.rituals.presentation

import app.cash.turbine.test
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.rituals.domain.model.DailyTask
import app.daylo.feature.rituals.domain.model.FocusSession
import app.daylo.feature.rituals.domain.model.Habit
import app.daylo.feature.rituals.domain.repository.RitualsRepository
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RitualsStoreTest {
    private val clock = TestAppClock(LocalDateTime(2026, 4, 15, 10, 0))

    @Test
    fun addsTasksTracksTopThreeAndLogsFocus() = runStoreTest {
        val repo = FakeRitualsRepository()
        val store = RitualsStore(
            clock = clock,
            observeTasks = ObserveDailyTasksUseCase(repo),
            observeUnfinished = ObserveUnfinishedTasksUseCase(repo),
            addTask = AddDailyTaskUseCase(repo),
            toggleTask = ToggleDailyTaskUseCase(repo),
            carryOver = CarryOverUnfinishedTasksUseCase(repo),
            deleteTask = DeleteDailyTaskUseCase(repo),
            observeHabits = ObserveHabitsProgressUseCase(repo),
            addHabit = AddHabitUseCase(repo),
            toggleHabit = ToggleHabitTodayUseCase(repo),
            deleteHabit = DeleteHabitUseCase(repo),
            observeFocusSessions = ObserveFocusSessionsUseCase(repo),
            observeFocusMinutes = ObserveFocusMinutesUseCase(repo),
            recordFocus = RecordFocusSessionUseCase(repo),
        ).apply { attach(backgroundScope) }

        store.onIntent(RitualsIntent.NewTaskTitleChanged("Call doctor"))
        store.onIntent(RitualsIntent.AddTask)
        store.onIntent(RitualsIntent.NewTaskTitleChanged("Send invoice"))
        store.onIntent(RitualsIntent.AddTask)
        store.onIntent(RitualsIntent.NewTaskTitleChanged("Pay gym"))
        store.onIntent(RitualsIntent.AddTask)
        store.onIntent(RitualsIntent.NewTaskTitleChanged("Clean desk"))
        store.onIntent(RitualsIntent.AddTask)

        assertEquals(3, store.state.value.topThreeTasks.size)
        assertEquals(1, store.state.value.overflowTasks.size)

        store.effects.test {
            repeat(4) { assertEquals(RitualsEffect.TaskAdded, awaitItem()) }
            store.onIntent(RitualsIntent.SelectFocusPreset(50))
            store.onIntent(RitualsIntent.CompleteFocusNow)
            assertEquals(RitualsEffect.FocusCompleted, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(50, store.state.value.focusMinutesToday)
        assertTrue(store.state.value.focusMinutesThisWeek >= 50)
    }

    private class FakeRitualsRepository : RitualsRepository {
        private var nextId = 1L
        private val tasks = MutableStateFlow<List<DailyTask>>(emptyList())
        private val habits = MutableStateFlow<List<Habit>>(emptyList())
        private val habitLogs = MutableStateFlow<Map<Long, Set<LocalDate>>>(emptyMap())
        private val sessions = MutableStateFlow<List<FocusSession>>(emptyList())

        override fun observeTasks(date: LocalDate): Flow<List<DailyTask>> =
            tasks.map { list -> list.filter { it.date == date } }

        override fun observeUnfinishedBefore(date: LocalDate): Flow<List<DailyTask>> =
            tasks.map { list -> list.filter { it.date < date && !it.done } }

        override suspend fun addTask(title: String, date: LocalDate, anchorPrayer: String?): Long {
            val id = nextId++
            tasks.value += DailyTask(id, title, date, anchorPrayer, false, tasks.value.size)
            return id
        }

        override suspend fun setTaskDone(id: Long, done: Boolean) {
            tasks.value = tasks.value.map { if (it.id == id) it.copy(done = done) else it }
        }

        override suspend fun carryOverUnfinished(beforeDate: LocalDate, targetDate: LocalDate) {
            tasks.value = tasks.value.map { if (it.date < beforeDate && !it.done) it.copy(date = targetDate) else it }
        }

        override suspend fun deleteTask(id: Long) {
            tasks.value = tasks.value.filterNot { it.id == id }
        }

        override fun observeActiveHabits(): Flow<List<Habit>> = habits

        override fun observeHabitLogsBetween(from: LocalDate, to: LocalDate): Flow<Map<Long, Set<LocalDate>>> =
            habitLogs

        override suspend fun addHabit(name: String, weeklyTarget: Int, colorArgb: Long): Long {
            val id = nextId++
            habits.value += Habit(id, name, weeklyTarget, colorArgb, true)
            return id
        }

        override suspend fun toggleHabitLog(habitId: Long, date: LocalDate, done: Boolean) {
            val cur = habitLogs.value[habitId].orEmpty()
            val updated = if (done) cur + date else cur - date
            habitLogs.value = habitLogs.value + (habitId to updated)
        }

        override suspend fun deleteHabit(id: Long) {
            habits.value = habits.value.filterNot { it.id == id }
        }

        override fun observeFocusBetween(from: LocalDate, to: LocalDate): Flow<List<FocusSession>> =
            sessions.map { list -> list.filter { it.date in from..to } }

        override fun observeFocusMinutesBetween(from: LocalDate, to: LocalDate): Flow<Int> =
            sessions.map { list -> list.filter { it.date in from..to }.sumOf { it.durationMinutes } }

        override suspend fun recordFocusSession(label: String, durationMinutes: Int, date: LocalDate): Long {
            val id = nextId++
            sessions.value += FocusSession(id, label, durationMinutes, date)
            return id
        }
    }
}
