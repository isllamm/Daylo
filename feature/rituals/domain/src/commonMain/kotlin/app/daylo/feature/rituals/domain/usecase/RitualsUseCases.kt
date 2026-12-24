package app.daylo.feature.rituals.domain.usecase

import app.daylo.feature.rituals.domain.model.DailyTask
import app.daylo.feature.rituals.domain.model.FocusSession
import app.daylo.feature.rituals.domain.model.HabitProgress
import app.daylo.feature.rituals.domain.repository.RitualsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

class ObserveDailyTasksUseCase(private val repository: RitualsRepository) {
    operator fun invoke(date: LocalDate): Flow<List<DailyTask>> = repository.observeTasks(date)
}

class ObserveUnfinishedTasksUseCase(private val repository: RitualsRepository) {
    operator fun invoke(beforeDate: LocalDate): Flow<List<DailyTask>> = repository.observeUnfinishedBefore(beforeDate)
}

class AddDailyTaskUseCase(private val repository: RitualsRepository) {
    suspend operator fun invoke(title: String, date: LocalDate, anchorPrayer: String? = null): Long =
        repository.addTask(title.trim(), date, anchorPrayer)
}

class ToggleDailyTaskUseCase(private val repository: RitualsRepository) {
    suspend operator fun invoke(id: Long, done: Boolean) = repository.setTaskDone(id, done)
}

class CarryOverUnfinishedTasksUseCase(private val repository: RitualsRepository) {
    suspend operator fun invoke(beforeDate: LocalDate, targetDate: LocalDate) =
        repository.carryOverUnfinished(beforeDate, targetDate)
}

class DeleteDailyTaskUseCase(private val repository: RitualsRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteTask(id)
}

class ObserveHabitsProgressUseCase(private val repository: RitualsRepository) {
    operator fun invoke(today: LocalDate, firstDayOfWeekOrdinal: Int = 6): Flow<List<HabitProgress>> {
        // Week starts on Sunday by default (DayOfWeek.SUNDAY has isoDayNumber = 7; shift accordingly).
        val daysSinceStart = ((today.dayOfWeek.ordinal - firstDayOfWeekOrdinal) + 7) % 7
        val weekStart = today.minus(daysSinceStart, DateTimeUnit.DAY)
        val weekEnd = weekStart.plus(6, DateTimeUnit.DAY)
        val weekDays = (0..6).map { weekStart.plus(it, DateTimeUnit.DAY) }
        return combine(
            repository.observeActiveHabits(),
            repository.observeHabitLogsBetween(weekStart, weekEnd),
        ) { habits, logs ->
            habits.map { habit ->
                val doneDates = logs[habit.id].orEmpty()
                HabitProgress(
                    habit = habit,
                    doneDates = doneDates,
                    weekDays = weekDays,
                    doneThisWeek = weekDays.count { it in doneDates },
                    doneToday = today in doneDates,
                )
            }
        }
    }
}

class AddHabitUseCase(private val repository: RitualsRepository) {
    suspend operator fun invoke(name: String, weeklyTarget: Int, colorArgb: Long = 0xFF1F8A6B): Long =
        repository.addHabit(name.trim(), weeklyTarget.coerceIn(1, 7), colorArgb)
}

class ToggleHabitTodayUseCase(private val repository: RitualsRepository) {
    suspend operator fun invoke(habitId: Long, date: LocalDate, done: Boolean) =
        repository.toggleHabitLog(habitId, date, done)
}

class DeleteHabitUseCase(private val repository: RitualsRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteHabit(id)
}

class ObserveFocusSessionsUseCase(private val repository: RitualsRepository) {
    operator fun invoke(from: LocalDate, to: LocalDate): Flow<List<FocusSession>> =
        repository.observeFocusBetween(from, to)
}

class ObserveFocusMinutesUseCase(private val repository: RitualsRepository) {
    operator fun invoke(from: LocalDate, to: LocalDate): Flow<Int> =
        repository.observeFocusMinutesBetween(from, to)
}

class RecordFocusSessionUseCase(private val repository: RitualsRepository) {
    suspend operator fun invoke(label: String, durationMinutes: Int, date: LocalDate): Long =
        repository.recordFocusSession(label.trim(), durationMinutes.coerceAtLeast(1), date)
}
