package app.daylo.feature.workout.domain.usecase

import app.daylo.core.common.AppClock
import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.model.SetAmount
import app.daylo.feature.workout.domain.model.WorkoutTemplate
import app.daylo.feature.workout.domain.repository.WorkoutRepository
import app.daylo.feature.workout.domain.repository.WorkoutTemplateRepository
import app.daylo.feature.workout.domain.rules.PrDetector
import app.daylo.feature.workout.domain.rules.WorkoutRules
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ObserveWorkoutTemplatesUseCase(private val repository: WorkoutTemplateRepository) {
    operator fun invoke(): Flow<List<WorkoutTemplate>> = repository.observeTemplates()
}

class SaveWorkoutTemplateUseCase(private val repository: WorkoutTemplateRepository) {
    suspend operator fun invoke(name: String, exerciseIds: List<Long>): Long =
        repository.saveTemplate(name.trim(), exerciseIds)
}

class DeleteWorkoutTemplateUseCase(private val repository: WorkoutTemplateRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteTemplate(id)
}

/**
 * Ensures every exercise in a routine preset exists, then resumes an open workout or starts a new one.
 */
class StartRoutinePresetUseCase(
    private val workouts: WorkoutRepository,
    private val clock: AppClock,
) {
    suspend operator fun invoke(exercises: List<Pair<String, ExerciseType>>): Long {
        exercises.forEach { (name, type) ->
            val trimmed = name.trim()
            if (trimmed.isNotEmpty() && workouts.exerciseNamed(trimmed) == null) {
                workouts.saveExercise(null, trimmed, type)
            }
        }
        val now = clock.now()
        val open = workouts.open()
        if (open != null) {
            val last = workouts.lastSetIn(open.id)?.doneAt
            if (!WorkoutRules.isForgotten(open, last, now)) return open.id
            workouts.finish(open.id, WorkoutRules.endOf(open, last, now))
        }
        return workouts.start(now)
    }
}

class IsPersonalRecordUseCase(private val workouts: WorkoutRepository) {
    suspend operator fun invoke(exerciseId: Long, candidate: SetAmount, type: ExerciseType): Boolean {
        val prior = workouts.observeSetsOf(exerciseId, Instant.fromEpochMilliseconds(0L)).first()
        return PrDetector.isNewPr(candidate, prior, type)
    }
}
