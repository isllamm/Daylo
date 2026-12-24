package app.daylo.feature.rituals.presentation

import app.daylo.feature.rituals.domain.model.DailyTask
import app.daylo.feature.rituals.domain.model.FocusSession
import app.daylo.feature.rituals.domain.model.HabitProgress

data class RitualsState(
    val loading: Boolean = true,
    val tasks: List<DailyTask> = emptyList(),
    val unfinishedYesterdayCount: Int = 0,
    val habits: List<HabitProgress> = emptyList(),
    val focusMinutesToday: Int = 0,
    val focusMinutesThisWeek: Int = 0,
    val recentFocus: List<FocusSession> = emptyList(),
    val newTaskTitle: String = "",
    val newHabitName: String = "",
    val newHabitTarget: Int = 5,
    val focusPresetMinutes: Int = 25,
    val focusLabel: String = "",
    val focusRemainingSeconds: Int = 25 * 60,
    val focusRunning: Boolean = false,
) {
    val topThreeTasks: List<DailyTask> get() = tasks.take(3)
    val overflowTasks: List<DailyTask> get() = tasks.drop(3)
    val topThreeDoneCount: Int get() = topThreeTasks.count { it.done }
}

sealed interface RitualsIntent {
    data class NewTaskTitleChanged(val value: String) : RitualsIntent
    data object AddTask : RitualsIntent
    data class ToggleTask(val id: Long, val done: Boolean) : RitualsIntent
    data class DeleteTask(val id: Long) : RitualsIntent
    data object CarryOverUnfinished : RitualsIntent

    data class NewHabitNameChanged(val value: String) : RitualsIntent
    data class NewHabitTargetChanged(val value: Int) : RitualsIntent
    data object AddHabit : RitualsIntent
    data class ToggleHabitToday(val habitId: Long, val done: Boolean) : RitualsIntent
    data class DeleteHabit(val id: Long) : RitualsIntent

    data class SelectFocusPreset(val minutes: Int) : RitualsIntent
    data class FocusLabelChanged(val value: String) : RitualsIntent
    data object ToggleFocusTimer : RitualsIntent
    data object ResetFocusTimer : RitualsIntent
    data object CompleteFocusNow : RitualsIntent
}

sealed interface RitualsEffect {
    data object FocusCompleted : RitualsEffect
    data object TaskAdded : RitualsEffect
    data object HabitAdded : RitualsEffect
}
