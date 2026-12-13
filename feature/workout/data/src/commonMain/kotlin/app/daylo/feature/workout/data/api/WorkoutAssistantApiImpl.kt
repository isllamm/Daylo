package app.daylo.feature.workout.data.api

import app.daylo.core.common.AppClock
import app.daylo.feature.workout.api.ExerciseProgressInfo
import app.daylo.feature.workout.api.WorkoutAssistantApi
import app.daylo.feature.workout.api.WorkoutHistoryInfo
import app.daylo.feature.workout.domain.repository.WorkoutRepository
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.flow.first
import kotlinx.datetime.toLocalDateTime

class WorkoutAssistantApiImpl(
    private val repository: WorkoutRepository,
    private val clock: AppClock,
) : WorkoutAssistantApi {

    override suspend fun recentWorkouts(limit: Int): List<WorkoutHistoryInfo> =
        repository.observeRecent(limit.coerceIn(1, 20)).first().map { summary ->
            WorkoutHistoryInfo(
                id = summary.id,
                date = summary.startedAt.toLocalDateTime(clock.timeZone()).date,
                exerciseNames = summary.exerciseNames,
                setCount = summary.setCount,
            )
        }

    override suspend fun exerciseProgress(query: String?, limit: Int): List<ExerciseProgressInfo> {
        val exercises = repository.observeExercises().first()
        val filter = query?.trim()?.takeIf { it.isNotEmpty() }
        val selected = if (filter == null) {
            exercises
        } else {
            exercises.filter { it.name.contains(filter, ignoreCase = true) }
        }.take(limit.coerceIn(1, 20))

        val since = clock.now() - 90.days
        return selected.map { exercise ->
            val sets = repository.observeSetsOf(exercise.id, since).first()
            ExerciseProgressInfo(
                name = exercise.name,
                kind = exercise.type.name.lowercase(),
                bestWeightGrams = sets.maxOfOrNull { it.amount.weightGrams } ?: 0,
                bestReps = sets.maxOfOrNull { it.amount.reps } ?: 0,
                bestSeconds = sets.maxOfOrNull { it.amount.seconds } ?: 0,
                loggedSets = sets.size,
            )
        }
    }
}
