package app.daylo.feature.rituals.domain.repository

import app.daylo.feature.rituals.domain.model.DailyTask
import app.daylo.feature.rituals.domain.model.FocusSession
import app.daylo.feature.rituals.domain.model.Habit
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface RitualsRepository {
    fun observeTasks(date: LocalDate): Flow<List<DailyTask>>
    fun observeUnfinishedBefore(date: LocalDate): Flow<List<DailyTask>>
    suspend fun addTask(title: String, date: LocalDate, anchorPrayer: String?): Long
    suspend fun setTaskDone(id: Long, done: Boolean)
    suspend fun carryOverUnfinished(beforeDate: LocalDate, targetDate: LocalDate)
    suspend fun deleteTask(id: Long)

    fun observeActiveHabits(): Flow<List<Habit>>
    fun observeHabitLogsBetween(from: LocalDate, to: LocalDate): Flow<Map<Long, Set<LocalDate>>>
    suspend fun addHabit(name: String, weeklyTarget: Int, colorArgb: Long): Long
    suspend fun toggleHabitLog(habitId: Long, date: LocalDate, done: Boolean)
    suspend fun deleteHabit(id: Long)

    fun observeFocusBetween(from: LocalDate, to: LocalDate): Flow<List<FocusSession>>
    fun observeFocusMinutesBetween(from: LocalDate, to: LocalDate): Flow<Int>
    suspend fun recordFocusSession(label: String, durationMinutes: Int, date: LocalDate): Long
}
