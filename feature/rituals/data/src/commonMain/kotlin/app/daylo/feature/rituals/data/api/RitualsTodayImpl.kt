package app.daylo.feature.rituals.data.api

import app.daylo.core.common.AppClock
import app.daylo.core.database.rituals.DailyTaskEntity
import app.daylo.core.database.rituals.RitualsDao
import app.daylo.feature.rituals.api.DailyTaskSummary
import app.daylo.feature.rituals.api.HabitWeekSummary
import app.daylo.feature.rituals.api.RitualsToday
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

class RitualsTodayImpl(
    private val dao: RitualsDao,
    private val clock: AppClock,
) : RitualsToday {
    override fun observeTasks(date: LocalDate): Flow<List<DailyTaskSummary>> =
        dao.observeTasks(date.toEpochDays()).map { list ->
            list.map {
                DailyTaskSummary(
                    id = it.id,
                    title = it.title,
                    date = LocalDate.fromEpochDays(it.date),
                    anchorPrayer = it.anchorPrayer,
                    done = it.done,
                )
            }
        }

    override fun observeUnfinishedCount(beforeDate: LocalDate): Flow<Int> =
        dao.observeUnfinishedBefore(beforeDate.toEpochDays()).map { it.size }

    override fun observeFocusMinutesBetween(from: LocalDate, to: LocalDate): Flow<Int> =
        dao.observeFocusMinutesBetween(from.toEpochDays(), to.toEpochDays())

    override fun observeHabitsSummary(from: LocalDate, to: LocalDate, today: LocalDate): Flow<List<HabitWeekSummary>> =
        combine(
            dao.observeActiveHabits(),
            dao.observeHabitLogsBetween(from.toEpochDays(), to.toEpochDays()),
        ) { habits, logs ->
            val byHabit = logs.groupBy { it.habitId }
            val todayEpoch = today.toEpochDays()
            habits.map { habit ->
                val entries = byHabit[habit.id].orEmpty()
                HabitWeekSummary(
                    id = habit.id,
                    name = habit.name,
                    weeklyTarget = habit.weeklyTarget,
                    doneThisWeek = entries.size,
                    doneToday = entries.any { it.date == todayEpoch },
                )
            }
        }

    override suspend fun toggleTask(id: Long, done: Boolean) = dao.setTaskDone(id, done)

    override suspend fun addTask(title: String, date: LocalDate, anchorPrayer: String?): Long {
        val day = date.toEpochDays()
        val nextPos = dao.maxTaskPosition(day) + 1
        return dao.insertTask(
            DailyTaskEntity(
                title = title.trim(),
                date = day,
                anchorPrayer = anchorPrayer,
                done = false,
                position = nextPos,
                createdAt = clock.now().toEpochMilliseconds(),
            ),
        )
    }

    override suspend fun carryOverUnfinished(beforeDate: LocalDate, targetDate: LocalDate) =
        dao.carryOverUnfinished(beforeDate.toEpochDays(), targetDate.toEpochDays())
}
