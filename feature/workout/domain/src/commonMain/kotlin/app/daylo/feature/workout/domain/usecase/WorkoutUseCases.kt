package app.daylo.feature.workout.domain.usecase

import app.daylo.core.common.AppClock
import app.daylo.feature.workout.domain.model.Exercise
import app.daylo.feature.workout.domain.model.ExerciseError
import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.model.LoggedSet
import app.daylo.feature.workout.domain.model.SetAmount
import app.daylo.feature.workout.domain.model.Workout
import app.daylo.feature.workout.domain.model.WorkoutSummary
import app.daylo.feature.workout.domain.repository.WorkoutRepository
import app.daylo.feature.workout.domain.rules.WorkoutRules
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

class ObserveExercisesUseCase(private val repository: WorkoutRepository) {
    operator fun invoke(): Flow<List<Exercise>> = repository.observeExercises()
}

class GetExerciseUseCase(private val repository: WorkoutRepository) {
    suspend operator fun invoke(id: Long): Exercise? = repository.exercise(id)
}

class GetOrCreateSuggestedExerciseUseCase(private val repository: WorkoutRepository) {
    /** Returns the existing exercise id if a match exists, otherwise saves a new one and returns its id. */
    suspend operator fun invoke(name: String, type: ExerciseType): Pair<Long, Boolean> {
        val existing = repository.exerciseNamed(name)
        return if (existing != null) existing.id to true else repository.saveExercise(null, name.trim(), type) to false
    }
}

class DeleteExerciseUseCase(private val repository: WorkoutRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteExercise(id)
}

class ObserveOpenWorkoutUseCase(private val repository: WorkoutRepository) {
    operator fun invoke(): Flow<Workout?> = repository.observeOpen()
}

class ObserveRecentWorkoutsUseCase(private val repository: WorkoutRepository) {
    operator fun invoke(limit: Int = WorkoutRules.RECENT_WORKOUTS): Flow<List<WorkoutSummary>> = repository.observeRecent(limit)
}

class ObserveWorkoutUseCase(private val repository: WorkoutRepository) {
    operator fun invoke(id: Long): Flow<Workout?> = repository.observeWorkout(id)
}

class GetWorkoutUseCase(private val repository: WorkoutRepository) {
    suspend operator fun invoke(id: Long): Workout? = repository.workout(id)
}

class DeleteWorkoutUseCase(private val repository: WorkoutRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteWorkout(id)
}

class ObserveWorkoutSetsUseCase(private val repository: WorkoutRepository) {
    operator fun invoke(workoutId: Long): Flow<List<LoggedSet>> = repository.observeSets(workoutId)
}

class ObserveExerciseSetsUseCase(private val repository: WorkoutRepository) {
    operator fun invoke(exerciseId: Long, since: Instant): Flow<List<LoggedSet>> = repository.observeSetsOf(exerciseId, since)
}

class GetLastSetUseCase(private val repository: WorkoutRepository) {
    suspend operator fun invoke(exerciseId: Long): LoggedSet? = repository.lastSet(exerciseId)
}

class DeleteSetUseCase(private val repository: WorkoutRepository) {
    suspend operator fun invoke(setId: Long) = repository.deleteSet(setId)
}

class ObserveRestSecondsUseCase(private val repository: WorkoutRepository) {
    operator fun invoke(): Flow<Int> = repository.restSeconds
}

class SetRestSecondsUseCase(private val repository: WorkoutRepository) {
    suspend operator fun invoke(seconds: Int) = repository.setRestSeconds(seconds)
}

/** Starts a workout, or goes back to the open one. One left open for hours is ended first. */
class StartWorkoutUseCase(private val repository: WorkoutRepository, private val clock: AppClock) {
    suspend operator fun invoke(): Long {
        val now = clock.now()
        val open = repository.open()
        if (open != null) {
            val last = repository.lastSetIn(open.id)?.doneAt
            if (!WorkoutRules.isForgotten(open, last, now)) return open.id
            close(open, last, now)
        }
        return repository.start(now)
    }

    private suspend fun close(workout: Workout, lastSetAt: Instant?, now: Instant) {
        if (lastSetAt == null) {
            repository.deleteWorkout(workout.id)
        } else {
            repository.finish(workout.id, WorkoutRules.endOf(workout, lastSetAt, now))
        }
    }
}

/** Ends a workout. One with no sets is not kept. Returns false when it was dropped. */
class FinishWorkoutUseCase(private val repository: WorkoutRepository, private val clock: AppClock) {
    suspend operator fun invoke(workoutId: Long): Boolean {
        val last = repository.lastSetIn(workoutId)?.doneAt
        if (last == null) {
            repository.deleteWorkout(workoutId)
            return false
        }
        val workout = repository.workout(workoutId) ?: return false
        repository.finish(workoutId, WorkoutRules.endOf(workout, last, clock.now()))
        return true
    }
}

/** Saves a set when its numbers make sense for the exercise. Returns the new set's id, or null. */
class LogSetUseCase(private val repository: WorkoutRepository, private val clock: AppClock) {
    suspend operator fun invoke(workoutId: Long, exercise: Exercise, amount: SetAmount): Long? {
        val clean = amount.cleanFor(exercise.type)
        if (!WorkoutRules.isValid(exercise.type, clean)) return null
        return repository.addSet(workoutId, exercise.id, exercise.type, clean, clock.now())
    }
}

/** Checks and saves an exercise. Its type can't change once it has sets, so old sets keep their meaning. */
class SaveExerciseUseCase(private val repository: WorkoutRepository) {
    suspend fun check(id: Long?, name: String): Set<ExerciseError> {
        val clean = name.trim()
        if (clean.isEmpty()) return setOf(ExerciseError.NameMissing)
        val same = repository.exerciseNamed(clean)
        return if (same != null && same.id != id) setOf(ExerciseError.NameTaken) else emptySet()
    }

    sealed interface Result {
        data class Saved(val id: Long) : Result
        data class Invalid(val errors: Set<ExerciseError>) : Result
    }

    suspend operator fun invoke(id: Long?, name: String, type: ExerciseType): Result {
        val errors = check(id, name)
        if (errors.isNotEmpty()) return Result.Invalid(errors)
        val existing = id?.let { repository.exercise(it) }
        val keptType = if (existing != null && existing.setCount > 0) existing.type else type
        return Result.Saved(repository.saveExercise(existing?.id, name.trim().take(WorkoutRules.NAME_MAX), keptType))
    }
}
