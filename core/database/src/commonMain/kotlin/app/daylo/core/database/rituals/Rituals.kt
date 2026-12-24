package app.daylo.core.database.rituals

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** A lightweight daily priority task, optionally anchored to a prayer period. */
@Entity(
    tableName = "daily_task",
    indices = [Index(value = ["date"])],
)
@Serializable
data class DailyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val date: Long,
    val anchorPrayer: String? = null,
    val done: Boolean = false,
    val position: Int = 0,
    val createdAt: Long,
)

/** A flexible weekly-target habit (allows rest days without punitive broken streaks). */
@Entity(tableName = "habit")
@Serializable
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val weeklyTarget: Int = 5,
    val colorArgb: Long = 0xFF1F8A6B,
    val active: Boolean = true,
    val createdAt: Long,
)

/** One completed check-in for a [HabitEntity] on [date] (epoch day). */
@Entity(
    tableName = "habit_log",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["habitId", "date"], unique = true)],
)
@Serializable
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val date: Long,
    val loggedAt: Long,
)

/** A completed Pomodoro / deep focus session. */
@Entity(
    tableName = "focus_session",
    indices = [Index(value = ["date"])],
)
@Serializable
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val durationMinutes: Int,
    val date: Long,
    val completedAt: Long,
)

@Dao
interface RitualsDao {
    // Tasks
    @Query("SELECT * FROM daily_task WHERE date = :date ORDER BY done ASC, position ASC, id ASC")
    fun observeTasks(date: Long): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_task WHERE date = :date ORDER BY done ASC, position ASC, id ASC")
    suspend fun tasksForDate(date: Long): List<DailyTaskEntity>

    @Query("SELECT * FROM daily_task WHERE date < :date AND done = 0 ORDER BY date DESC, id ASC")
    fun observeUnfinishedBefore(date: Long): Flow<List<DailyTaskEntity>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM daily_task WHERE date = :date")
    suspend fun maxTaskPosition(date: Long): Int

    @Insert
    suspend fun insertTask(task: DailyTaskEntity): Long

    @Query("UPDATE daily_task SET done = :done WHERE id = :id")
    suspend fun setTaskDone(id: Long, done: Boolean)

    @Query("UPDATE daily_task SET date = :targetDate WHERE date < :beforeDate AND done = 0")
    suspend fun carryOverUnfinished(beforeDate: Long, targetDate: Long)

    @Query("DELETE FROM daily_task WHERE id = :id")
    suspend fun deleteTask(id: Long)

    // Habits
    @Query("SELECT * FROM habit WHERE active = 1 ORDER BY createdAt ASC, id ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit WHERE id = :id")
    suspend fun habitById(id: Long): HabitEntity?

    @Insert
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("DELETE FROM habit WHERE id = :id")
    suspend fun deleteHabit(id: Long)

    @Query("SELECT * FROM habit_log WHERE date >= :fromDay AND date <= :toDay ORDER BY date ASC")
    fun observeHabitLogsBetween(fromDay: Long, toDay: Long): Flow<List<HabitLogEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHabitLog(log: HabitLogEntity): Long

    @Query("DELETE FROM habit_log WHERE habitId = :habitId AND date = :date")
    suspend fun deleteHabitLog(habitId: Long, date: Long)

    // Focus sessions
    @Query("SELECT * FROM focus_session WHERE date >= :fromDay AND date <= :toDay ORDER BY completedAt DESC")
    fun observeFocusBetween(fromDay: Long, toDay: Long): Flow<List<FocusSessionEntity>>

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM focus_session WHERE date >= :fromDay AND date <= :toDay")
    fun observeFocusMinutesBetween(fromDay: Long, toDay: Long): Flow<Int>

    @Insert
    suspend fun insertFocusSession(session: FocusSessionEntity): Long
}
