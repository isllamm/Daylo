package app.daylo.feature.workout.domain.repository

import app.daylo.feature.workout.domain.model.Exercise
import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.model.LoggedSet
import app.daylo.feature.workout.domain.model.SetAmount
import app.daylo.feature.workout.domain.model.Workout
import app.daylo.feature.workout.domain.model.WorkoutSummary
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {
    /** Every exercise, the most recently done first, then never-done ones by name. */
    fun observeExercises(): Flow<List<Exercise>>
    suspend fun exercise(id: Long): Exercise?

    /** The exercise with this name, ignoring case; null when there is none. */
    suspend fun exerciseNamed(name: String): Exercise?
    suspend fun saveExercise(id: Long?, name: String, type: ExerciseType): Long

    /** Also removes the exercise's sets, and any finished workout left with no sets. */
    suspend fun deleteExercise(id: Long)

    fun observeOpen(): Flow<Workout?>
    suspend fun open(): Workout?
    suspend fun start(at: Instant): Long
    suspend fun finish(id: Long, at: Instant)
    suspend fun deleteWorkout(id: Long)
    fun observeWorkout(id: Long): Flow<Workout?>
    suspend fun workout(id: Long): Workout?
    fun observeRecent(limit: Int): Flow<List<WorkoutSummary>>

    fun observeSets(workoutId: Long): Flow<List<LoggedSet>>
    fun observeSetsOf(exerciseId: Long, since: Instant): Flow<List<LoggedSet>>
    suspend fun lastSet(exerciseId: Long): LoggedSet?
    suspend fun lastSetIn(workoutId: Long): LoggedSet?
    suspend fun addSet(workoutId: Long, exerciseId: Long, type: ExerciseType, amount: SetAmount, at: Instant): Long
    suspend fun deleteSet(id: Long)

    /** How long the rest timer runs after each set. */
    val restSeconds: Flow<Int>
    suspend fun setRestSeconds(seconds: Int)
}
