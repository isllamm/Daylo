package app.daylo.feature.rituals.api

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

data class DailyTaskSummary(
    val id: Long,
    val title: String,
    val date: LocalDate,
    val anchorPrayer: String? = null,
    val done: Boolean,
)

data class HabitWeekSummary(
    val id: Long,
    val name: String,
    val weeklyTarget: Int,
    val doneThisWeek: Int,
    val doneToday: Boolean,
)

/** Public contract other features and the shell use to read/update rituals, tasks, and focus time. */
interface RitualsToday {
    fun observeTasks(date: LocalDate): Flow<List<DailyTaskSummary>>
    fun observeUnfinishedCount(beforeDate: LocalDate): Flow<Int>
    fun observeFocusMinutesBetween(from: LocalDate, to: LocalDate): Flow<Int>
    fun observeHabitsSummary(from: LocalDate, to: LocalDate, today: LocalDate): Flow<List<HabitWeekSummary>>
    suspend fun toggleTask(id: Long, done: Boolean)
    suspend fun addTask(title: String, date: LocalDate, anchorPrayer: String? = null): Long
    suspend fun carryOverUnfinished(beforeDate: LocalDate, targetDate: LocalDate)
}
