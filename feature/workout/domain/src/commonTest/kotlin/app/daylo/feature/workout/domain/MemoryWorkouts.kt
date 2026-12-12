package app.daylo.feature.workout.domain

import app.daylo.feature.workout.domain.model.Exercise
import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.model.LoggedSet
import app.daylo.feature.workout.domain.model.SetAmount
import app.daylo.feature.workout.domain.model.Workout
import app.daylo.feature.workout.domain.model.WorkoutSummary
import app.daylo.feature.workout.domain.repository.WorkoutRepository
import app.daylo.feature.workout.domain.rules.WorkoutRules
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Keeps workouts in memory, the way the database would. */
class MemoryWorkouts : WorkoutRepository {
    private data class Row(val id: Long, val name: String, val type: ExerciseType)

    private val exercises = MutableStateFlow<List<Row>>(emptyList())
    val workouts = MutableStateFlow<List<Workout>>(emptyList())
    val sets = MutableStateFlow<List<LoggedSet>>(emptyList())
    private val rest = MutableStateFlow(WorkoutRules.DEFAULT_REST)
    private var nextId = 1L

    private fun stats(row: Row, sets: List<LoggedSet>): Exercise {
        val own = sets.filter { it.exerciseId == row.id }
        return Exercise(row.id, row.name, row.type, own.maxOfOrNull { it.doneAt }, own.size)
    }

    override fun observeExercises(): Flow<List<Exercise>> = combine(exercises, sets) { rows, sets ->
        rows.map { stats(it, sets) }.sortedWith(compareBy<Exercise>({ it.lastDone == null }, { -(it.lastDone?.toEpochMilliseconds() ?: 0) }, { it.name.lowercase() }))
    }

    override suspend fun exercise(id: Long): Exercise? = exercises.value.firstOrNull { it.id == id }?.let { stats(it, sets.value) }

    override suspend fun exerciseNamed(name: String): Exercise? =
        exercises.value.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }?.let { stats(it, sets.value) }

    override suspend fun saveExercise(id: Long?, name: String, type: ExerciseType): Long {
        if (id != null && exercises.value.any { it.id == id }) {
            exercises.value = exercises.value.map { if (it.id == id) Row(id, name, type) else it }
            return id
        }
        val newId = nextId++
        exercises.value = exercises.value + Row(newId, name, type)
        return newId
    }

    override suspend fun deleteExercise(id: Long) {
        exercises.value = exercises.value.filterNot { it.id == id }
        sets.value = sets.value.filterNot { it.exerciseId == id }
        workouts.value = workouts.value.filter { workout -> workout.endedAt == null || sets.value.any { it.workoutId == workout.id } }
    }

    override fun observeOpen(): Flow<Workout?> = workouts.map { all -> all.lastOrNull { it.endedAt == null } }

    override suspend fun open(): Workout? = workouts.value.lastOrNull { it.endedAt == null }

    override suspend fun start(at: Instant): Long {
        val id = nextId++
        workouts.value = workouts.value + Workout(id, at, null)
        return id
    }

    override suspend fun finish(id: Long, at: Instant) {
        workouts.value = workouts.value.map { if (it.id == id) it.copy(endedAt = at) else it }
    }

    override suspend fun deleteWorkout(id: Long) {
        workouts.value = workouts.value.filterNot { it.id == id }
        sets.value = sets.value.filterNot { it.workoutId == id }
    }

    override fun observeWorkout(id: Long): Flow<Workout?> = workouts.map { all -> all.firstOrNull { it.id == id } }

    override suspend fun workout(id: Long): Workout? = workouts.value.firstOrNull { it.id == id }

    override fun observeRecent(limit: Int): Flow<List<WorkoutSummary>> = combine(workouts, sets, exercises) { workouts, sets, rows ->
        workouts.filter { it.endedAt != null }.sortedByDescending { it.startedAt }.take(limit).map { workout ->
            val own = sets.filter { it.workoutId == workout.id }
            val names = own.map { it.exerciseId }.distinct().mapNotNull { id -> rows.firstOrNull { it.id == id }?.name }
            WorkoutSummary(workout.id, workout.startedAt, workout.endedAt!!, names, own.size)
        }
    }

    override fun observeSets(workoutId: Long): Flow<List<LoggedSet>> = sets.map { all -> all.filter { it.workoutId == workoutId } }

    override fun observeSetsOf(exerciseId: Long, since: Instant): Flow<List<LoggedSet>> =
        sets.map { all -> all.filter { it.exerciseId == exerciseId && it.doneAt >= since } }

    override suspend fun lastSet(exerciseId: Long): LoggedSet? = sets.value.lastOrNull { it.exerciseId == exerciseId }

    override suspend fun lastSetIn(workoutId: Long): LoggedSet? = sets.value.lastOrNull { it.workoutId == workoutId }

    override suspend fun addSet(workoutId: Long, exerciseId: Long, type: ExerciseType, amount: SetAmount, at: Instant): Long {
        val id = nextId++
        sets.value = sets.value + LoggedSet(id, workoutId, exerciseId, amount, at)
        return id
    }

    override suspend fun deleteSet(id: Long) {
        sets.value = sets.value.filterNot { it.id == id }
    }

    override val restSeconds: Flow<Int> = rest

    override suspend fun setRestSeconds(seconds: Int) {
        rest.value = seconds
    }
}
