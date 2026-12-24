package app.daylo.feature.rituals.data.repository

import app.daylo.core.common.AppClock
import app.daylo.core.database.rituals.DailyTaskEntity
import app.daylo.core.database.rituals.FocusSessionEntity
import app.daylo.core.database.rituals.HabitEntity
import app.daylo.core.database.rituals.HabitLogEntity
import app.daylo.core.database.rituals.RitualsDao
import app.daylo.feature.rituals.domain.model.DailyTask
import app.daylo.feature.rituals.domain.model.FocusSession
import app.daylo.feature.rituals.domain.model.Habit
import app.daylo.feature.rituals.domain.repository.RitualsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

class RoomRitualsRepository(
    private val dao: RitualsDao,
    private val clock: AppClock,
) : RitualsRepository {
    override fun observeTasks(date: LocalDate): Flow<List<DailyTask>> =
        dao.observeTasks(date.toEpochDays()).map { list -> list.map { it.toDomain() } }

    override fun observeUnfinishedBefore(date: LocalDate): Flow<List<DailyTask>> =
        dao.observeUnfinishedBefore(date.toEpochDays()).map { list -> list.map { it.toDomain() } }

    override suspend fun addTask(title: String, date: LocalDate, anchorPrayer: String?): Long {
        val day = date.toEpochDays()
        val nextPos = dao.maxTaskPosition(day) + 1
        return dao.insertTask(
            DailyTaskEntity(
                title = title,
                date = day,
                anchorPrayer = anchorPrayer,
                done = false,
                position = nextPos,
                createdAt = clock.now().toEpochMilliseconds(),
            ),
        )
    }

    override suspend fun setTaskDone(id: Long, done: Boolean) = dao.setTaskDone(id, done)

    override suspend fun carryOverUnfinished(beforeDate: LocalDate, targetDate: LocalDate) =
        dao.carryOverUnfinished(beforeDate.toEpochDays(), targetDate.toEpochDays())

    override suspend fun deleteTask(id: Long) = dao.deleteTask(id)

    override fun observeActiveHabits(): Flow<List<Habit>> =
        dao.observeActiveHabits().map { list ->
            list.map { Habit(it.id, it.name, it.weeklyTarget, it.colorArgb, it.active) }
        }

    override fun observeHabitLogsBetween(from: LocalDate, to: LocalDate): Flow<Map<Long, Set<LocalDate>>> =
        dao.observeHabitLogsBetween(from.toEpochDays(), to.toEpochDays()).map { rows ->
            rows.groupBy({ it.habitId }, { LocalDate.fromEpochDays(it.date) })
                .mapValues { (_, dates) -> dates.toSet() }
        }

    override suspend fun addHabit(name: String, weeklyTarget: Int, colorArgb: Long): Long =
        dao.insertHabit(
            HabitEntity(
                name = name,
                weeklyTarget = weeklyTarget,
                colorArgb = colorArgb,
                active = true,
                createdAt = clock.now().toEpochMilliseconds(),
            ),
        )

    override suspend fun toggleHabitLog(habitId: Long, date: LocalDate, done: Boolean) {
        if (done) {
            dao.insertHabitLog(
                HabitLogEntity(
                    habitId = habitId,
                    date = date.toEpochDays(),
                    loggedAt = clock.now().toEpochMilliseconds(),
                ),
            )
        } else {
            dao.deleteHabitLog(habitId, date.toEpochDays())
        }
    }

    override suspend fun deleteHabit(id: Long) = dao.deleteHabit(id)

    override fun observeFocusBetween(from: LocalDate, to: LocalDate): Flow<List<FocusSession>> =
        dao.observeFocusBetween(from.toEpochDays(), to.toEpochDays()).map { list ->
            list.map { FocusSession(it.id, it.label, it.durationMinutes, LocalDate.fromEpochDays(it.date)) }
        }

    override fun observeFocusMinutesBetween(from: LocalDate, to: LocalDate): Flow<Int> =
        dao.observeFocusMinutesBetween(from.toEpochDays(), to.toEpochDays())

    override suspend fun recordFocusSession(label: String, durationMinutes: Int, date: LocalDate): Long =
        dao.insertFocusSession(
            FocusSessionEntity(
                label = label,
                durationMinutes = durationMinutes,
                date = date.toEpochDays(),
                completedAt = clock.now().toEpochMilliseconds(),
            ),
        )

    private fun DailyTaskEntity.toDomain() = DailyTask(
        id = id,
        title = title,
        date = LocalDate.fromEpochDays(date),
        anchorPrayer = anchorPrayer,
        done = done,
        position = position,
    )
}
