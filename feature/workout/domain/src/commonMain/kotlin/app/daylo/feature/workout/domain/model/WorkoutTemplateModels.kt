package app.daylo.feature.workout.domain.model

data class WorkoutTemplate(
    val id: Long,
    val name: String,
    val exerciseIds: List<Long>,
)

/** Ready-made starter routine preset so a user can start a structured workout in one tap. */
data class BuiltInRoutinePreset(
    val id: String,
    val exercises: List<Pair<String, ExerciseType>>,
) {
    companion object {
        val Push = BuiltInRoutinePreset(
            id = "push",
            exercises = listOf(
                "Bench press" to ExerciseType.Weight,
                "Overhead press" to ExerciseType.Weight,
                "Push-up" to ExerciseType.Reps,
            ),
        )
        val Pull = BuiltInRoutinePreset(
            id = "pull",
            exercises = listOf(
                "Row" to ExerciseType.Weight,
                "Deadlift" to ExerciseType.Weight,
                "Pull-up" to ExerciseType.Reps,
            ),
        )
        val Legs = BuiltInRoutinePreset(
            id = "legs",
            exercises = listOf(
                "Squat" to ExerciseType.Weight,
                "Deadlift" to ExerciseType.Weight,
                "Plank" to ExerciseType.Time,
            ),
        )
        val FullBody = BuiltInRoutinePreset(
            id = "full_body",
            exercises = listOf(
                "Squat" to ExerciseType.Weight,
                "Bench press" to ExerciseType.Weight,
                "Row" to ExerciseType.Weight,
                "Plank" to ExerciseType.Time,
            ),
        )

        val all = listOf(Push, Pull, Legs, FullBody)
    }
}
