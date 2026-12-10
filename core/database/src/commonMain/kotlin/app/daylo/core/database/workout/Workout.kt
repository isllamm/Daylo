package app.daylo.core.database.workout

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "exercise", indices = [Index("name")])
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** "weight" (reps with a weight), "reps" (reps only) or "time" (seconds held). */
    val type: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
@Entity(tableName = "workout", indices = [Index("startedAt"), Index("endedAt")])
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Epoch milliseconds. */
    val startedAt: Long,
    /** Null while the workout is still being logged. */
    val endedAt: Long?,
)

/** One set. Weights are in grams so 2.5 kg steps never round; the screen shows kg. */
@Serializable
@Entity(
    tableName = "workout_set",
    foreignKeys = [
        ForeignKey(entity = WorkoutEntity::class, parentColumns = ["id"], childColumns = ["workoutId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("workoutId"), Index(value = ["exerciseId", "doneAt"])],
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val exerciseId: Long,
    val reps: Int?,
    val weightGrams: Int?,
    val seconds: Int?,
    /** Epoch milliseconds. */
    val doneAt: Long,
)

/** An exercise with when it was last done and how many sets it has. */
data class ExerciseStats(
    val id: Long,
    val name: String,
    val type: String,
    val lastDone: Long?,
    val setCount: Int,
)

data class WorkoutSummaryRow(
    val id: Long,
    val startedAt: Long,
    val endedAt: Long,
    val setCount: Int,
)

data class WorkoutExerciseName(
    val workoutId: Long,
    val name: String,
    val firstDone: Long,
)

@Dao
interface WorkoutDao {
    @Query(
        """
        SELECT e.id, e.name, e.type, MAX(s.doneAt) AS lastDone, COUNT(s.id) AS setCount
        FROM exercise e LEFT JOIN workout_set s ON s.exerciseId = e.id
        GROUP BY e.id
        ORDER BY lastDone IS NULL, lastDone DESC, e.name COLLATE NOCASE, e.id
        """,
    )
    fun observeExercises(): Flow<List<ExerciseStats>>

    @Query(
        """
        SELECT e.id, e.name, e.type, MAX(s.doneAt) AS lastDone, COUNT(s.id) AS setCount
        FROM exercise e LEFT JOIN workout_set s ON s.exerciseId = e.id
        WHERE e.id = :id
        GROUP BY e.id
        """,
    )
    suspend fun exercise(id: Long): ExerciseStats?

    @Query("SELECT * FROM exercise WHERE id = :id")
    suspend fun exerciseRow(id: Long): ExerciseEntity?

    @Query("SELECT * FROM exercise WHERE name = :name COLLATE NOCASE ORDER BY id LIMIT 1")
    suspend fun exerciseNamed(name: String): ExerciseEntity?

    @Insert
    suspend fun insertExercise(exercise: ExerciseEntity): Long

    @Update
    suspend fun updateExercise(exercise: ExerciseEntity)

    @Query("DELETE FROM exercise WHERE id = :id")
    suspend fun deleteExercise(id: Long)

    @Query("SELECT * FROM workout WHERE endedAt IS NULL ORDER BY startedAt DESC, id DESC LIMIT 1")
    fun observeOpen(): Flow<WorkoutEntity?>

    @Query("SELECT * FROM workout WHERE endedAt IS NULL ORDER BY startedAt DESC, id DESC LIMIT 1")
    suspend fun open(): WorkoutEntity?

    @Insert
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Query("UPDATE workout SET endedAt = :endedAt WHERE id = :id")
    suspend fun finish(id: Long, endedAt: Long)

    @Query("DELETE FROM workout WHERE id = :id")
    suspend fun deleteWorkout(id: Long)

    @Query("SELECT * FROM workout WHERE id = :id")
    fun observeWorkout(id: Long): Flow<WorkoutEntity?>

    @Query("SELECT * FROM workout WHERE id = :id")
    suspend fun workout(id: Long): WorkoutEntity?

    /** Finished workouts, newest first. */
    @Query(
        """
        SELECT w.id, w.startedAt, w.endedAt, COUNT(s.id) AS setCount
        FROM workout w JOIN workout_set s ON s.workoutId = w.id
        WHERE w.endedAt IS NOT NULL
        GROUP BY w.id
        ORDER BY w.startedAt DESC, w.id DESC
        LIMIT :limit
        """,
    )
    fun observeRecent(limit: Int): Flow<List<WorkoutSummaryRow>>

    /** The exercises of those same workouts, each once, in the order they were first done. */
    @Query(
        """
        SELECT s.workoutId AS workoutId, e.name AS name, MIN(s.doneAt) AS firstDone
        FROM workout_set s JOIN exercise e ON e.id = s.exerciseId
        WHERE s.workoutId IN (
            SELECT id FROM workout WHERE endedAt IS NOT NULL ORDER BY startedAt DESC, id DESC LIMIT :limit
        )
        GROUP BY s.workoutId, s.exerciseId
        ORDER BY s.workoutId, firstDone
        """,
    )
    fun observeRecentNames(limit: Int): Flow<List<WorkoutExerciseName>>

    @Query("SELECT * FROM workout_set WHERE workoutId = :workoutId ORDER BY doneAt, id")
    fun observeSets(workoutId: Long): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_set WHERE exerciseId = :exerciseId AND doneAt >= :since ORDER BY doneAt, id")
    fun observeSetsOf(exerciseId: Long, since: Long): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_set WHERE exerciseId = :exerciseId ORDER BY doneAt DESC, id DESC LIMIT 1")
    suspend fun lastSetOf(exerciseId: Long): WorkoutSetEntity?

    @Query("SELECT * FROM workout_set WHERE workoutId = :workoutId ORDER BY doneAt DESC, id DESC LIMIT 1")
    suspend fun lastSetIn(workoutId: Long): WorkoutSetEntity?

    @Insert
    suspend fun insertSet(set: WorkoutSetEntity): Long

    @Query("DELETE FROM workout_set WHERE id = :id")
    suspend fun deleteSet(id: Long)

    /** Finished workouts with no sets left (after an exercise is deleted) are not kept. */
    @Query("DELETE FROM workout WHERE endedAt IS NOT NULL AND id NOT IN (SELECT workoutId FROM workout_set)")
    suspend fun deleteEmptyFinishedWorkouts()
}
