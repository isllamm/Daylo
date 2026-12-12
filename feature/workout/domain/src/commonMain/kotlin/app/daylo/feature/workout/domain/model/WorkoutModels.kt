package app.daylo.feature.workout.domain.model

import kotlin.time.Instant

/** What a set of this exercise counts: reps with a weight, reps only, or time held. */
enum class ExerciseType { Weight, Reps, Time }

data class Exercise(
    val id: Long,
    val name: String,
    val type: ExerciseType,
    /** When its last set was done; null when never. */
    val lastDone: Instant? = null,
    val setCount: Int = 0,
)

/** The numbers of one set. Which of them count depends on the exercise type. */
data class SetAmount(val reps: Int = 0, val weightGrams: Int = 0, val seconds: Int = 0) {
    /** Keeps only the numbers [type] uses, so nothing stale is stored. */
    fun cleanFor(type: ExerciseType): SetAmount = when (type) {
        ExerciseType.Weight -> SetAmount(reps = reps, weightGrams = weightGrams)
        ExerciseType.Reps -> SetAmount(reps = reps)
        ExerciseType.Time -> SetAmount(seconds = seconds)
    }
}

data class LoggedSet(
    val id: Long,
    val workoutId: Long,
    val exerciseId: Long,
    val amount: SetAmount,
    val doneAt: Instant,
)

/** A workout is open (still being logged) until it has an end. */
data class Workout(val id: Long, val startedAt: Instant, val endedAt: Instant?)

/** A finished workout for the history list. [exerciseNames] are in the order they were first done. */
data class WorkoutSummary(
    val id: Long,
    val startedAt: Instant,
    val endedAt: Instant,
    val exerciseNames: List<String>,
    val setCount: Int,
)

enum class ExerciseError { NameMissing, NameTaken }
