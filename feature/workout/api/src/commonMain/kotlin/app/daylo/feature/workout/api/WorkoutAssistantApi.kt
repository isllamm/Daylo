package app.daylo.feature.workout.api

import kotlinx.datetime.LocalDate

data class WorkoutHistoryInfo(
    val id: Long,
    val date: LocalDate,
    val exerciseNames: List<String>,
    val setCount: Int,
)

data class ExerciseProgressInfo(
    val name: String,
    val kind: String,
    val bestWeightGrams: Int,
    val bestReps: Int,
    val bestSeconds: Int,
    val loggedSets: Int,
)

/** Workout summary capability exposed to the Assistant feature. */
interface WorkoutAssistantApi {
    suspend fun recentWorkouts(limit: Int = 10): List<WorkoutHistoryInfo>
    suspend fun exerciseProgress(query: String? = null, limit: Int = 8): List<ExerciseProgressInfo>
}
