package app.daylo.feature.workout.presentation

import app.daylo.feature.workout.domain.model.Exercise
import app.daylo.feature.workout.domain.model.ExerciseError
import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.model.LoggedSet
import app.daylo.feature.workout.domain.model.SetAmount
import app.daylo.feature.workout.domain.model.Workout
import app.daylo.feature.workout.domain.model.WorkoutSummary
import app.daylo.feature.workout.domain.model.WorkoutTemplate
import app.daylo.feature.workout.domain.rules.WorkoutRules
import kotlin.time.Instant

/** The workout being logged, as the Workout page shows it. */
data class OpenWorkout(val id: Long, val startedAt: Instant, val setCount: Int)

data class WorkoutState(
    val loading: Boolean = true,
    val open: OpenWorkout? = null,
    val exercises: List<Exercise> = emptyList(),
    /** The exercise the chart shows; null when nothing has been logged yet. */
    val chartExerciseId: Long? = null,
    /** Best set per week, oldest first (grams, reps or seconds, by the exercise type). */
    val chart: List<Int> = emptyList(),
    val recent: List<WorkoutSummary> = emptyList(),
    val templates: List<WorkoutTemplate> = emptyList(),
    val starting: Boolean = false,
) {
    val chartExercise: Exercise? get() = exercises.firstOrNull { it.id == chartExerciseId }

    /** Exercises with at least one set: the chart can show them. */
    val doneExercises: List<Exercise> get() = exercises.filter { it.setCount > 0 }

    val isEmpty: Boolean get() = !loading && open == null && exercises.isEmpty() && recent.isEmpty()
}

sealed interface WorkoutIntent {
    /** Starts a workout, or goes back to the open one. */
    data object Start : WorkoutIntent
    data class StartPreset(val exercises: List<Pair<String, ExerciseType>>) : WorkoutIntent
    data class StartTemplate(val templateId: Long) : WorkoutIntent
    data class ShowProgress(val exerciseId: Long) : WorkoutIntent
    data class OpenHistory(val workoutId: Long) : WorkoutIntent
    data object AddExercise : WorkoutIntent
    data class OpenExercise(val exerciseId: Long) : WorkoutIntent
}

sealed interface WorkoutEffect {
    data class OpenLog(val workoutId: Long) : WorkoutEffect
    data class OpenHistory(val workoutId: Long) : WorkoutEffect
    data object AddExercise : WorkoutEffect
    data class OpenExercise(val exerciseId: Long) : WorkoutEffect
}

/** The sets of one exercise in this workout, in the order they were done. */
data class SetGroup(val exercise: Exercise, val sets: List<LoggedSet>)

data class WorkoutLogState(
    val loading: Boolean = true,
    /** The workout was finished or deleted somewhere else; the screen just closes. */
    val gone: Boolean = false,
    val startedAt: Instant? = null,
    val exercises: List<Exercise> = emptyList(),
    val selectedId: Long? = null,
    /** The numbers the next set will have. A weight of -1 means the weight box holds no valid number. */
    val amount: SetAmount = SetAmount(),
    /** Changes when the numbers are set from outside the weight box (choosing an exercise, − or +), so the box refills. */
    val amountVersion: Int = 0,
    /** The set "Repeat last set" copies: this exercise's last set, today or before. */
    val lastSet: LoggedSet? = null,
    val sets: List<LoggedSet> = emptyList(),
    val restSeconds: Int = WorkoutRules.DEFAULT_REST,
    /** When the rest after the last set ends; null when no rest is running. */
    val restUntil: Instant? = null,
    val saving: Boolean = false,
    val lastLoggedWasPr: Boolean = false,
    val prPopToggle: Boolean = false,
    val confirmFinish: Boolean = false,
) {
    val selected: Exercise? get() = exercises.firstOrNull { it.id == selectedId }

    /** The next set is the same as the last one, so the button says "Repeat last set". */
    val isRepeat: Boolean
        get() {
            val exercise = selected ?: return false
            val last = lastSet ?: return false
            return last.amount.cleanFor(exercise.type) == amount.cleanFor(exercise.type)
        }

    val canLog: Boolean get() = selected?.let { WorkoutRules.isValid(it.type, amount.cleanFor(it.type)) } == true && !saving

    /** This workout's sets, one group per exercise, in the order the exercises were started. */
    val groups: List<SetGroup>
        get() {
            val byId = exercises.associateBy { it.id }
            return sets.groupBy { it.exerciseId }.mapNotNull { (id, sets) -> byId[id]?.let { SetGroup(it, sets) } }
        }
}

sealed interface WorkoutLogIntent {
    data class Choose(val exerciseId: Long) : WorkoutLogIntent
    data class Reps(val reps: Int) : WorkoutLogIntent
    /** Typed in the weight box; null when the box holds no valid number. */
    data class Weight(val grams: Int?) : WorkoutLogIntent
    /** The − and + next to the weight box: 2.5 kg at a time. */
    data class WeightStep(val up: Boolean) : WorkoutLogIntent
    data class Seconds(val seconds: Int) : WorkoutLogIntent
    /** Logs the next set; when nothing was changed this repeats the last set. */
    data object Log : WorkoutLogIntent
    data class DeleteSet(val setId: Long) : WorkoutLogIntent
    data object RestLonger : WorkoutLogIntent
    data object RestShorter : WorkoutLogIntent
    data object SkipRest : WorkoutLogIntent
    data object NewExercise : WorkoutLogIntent
    /** Adds a suggested exercise in one tap. The name comes from the screen, in the app's language. */
    data class AddSuggested(val name: String, val type: ExerciseType) : WorkoutLogIntent
    data object Finish : WorkoutLogIntent
    data object ConfirmFinish : WorkoutLogIntent
    data object CancelFinish : WorkoutLogIntent
    data object Back : WorkoutLogIntent
}

sealed interface WorkoutLogEffect {
    data object SetLogged : WorkoutLogEffect
    data object PersonalRecord : WorkoutLogEffect
    /** [kept] is false when the workout had no sets and was dropped. */
    data class Finished(val kept: Boolean) : WorkoutLogEffect
    data object NewExercise : WorkoutLogEffect
    data object Back : WorkoutLogEffect
}

data class WorkoutDetailState(
    val loading: Boolean = true,
    val workout: Workout? = null,
    val groups: List<SetGroup> = emptyList(),
    val confirmDelete: Boolean = false,
) {
    val setCount: Int get() = groups.sumOf { it.sets.size }
}

sealed interface WorkoutDetailIntent {
    data object Delete : WorkoutDetailIntent
    data object ConfirmDelete : WorkoutDetailIntent
    data object CancelDelete : WorkoutDetailIntent
    data object Back : WorkoutDetailIntent
}

sealed interface WorkoutDetailEffect {
    data object Deleted : WorkoutDetailEffect
    data object Back : WorkoutDetailEffect
}

data class ExerciseEditState(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    /** Changes when a saved exercise loads, so the name box refills. */
    val formVersion: Int = 0,
    val name: String = "",
    val type: ExerciseType = ExerciseType.Weight,
    /** Sets logged with this exercise. Its type is fixed once there are any. */
    val setCount: Int = 0,
    val errors: Set<ExerciseError> = emptySet(),
    val saving: Boolean = false,
    val confirmDelete: Boolean = false,
) {
    val typeLocked: Boolean get() = setCount > 0
}

sealed interface ExerciseEditIntent {
    data class Name(val text: String) : ExerciseEditIntent
    data class Type(val type: ExerciseType) : ExerciseEditIntent
    data object Save : ExerciseEditIntent
    data object Delete : ExerciseEditIntent
    data object ConfirmDelete : ExerciseEditIntent
    data object CancelDelete : ExerciseEditIntent
    data object Back : ExerciseEditIntent
}

sealed interface ExerciseEditEffect {
    data object Saved : ExerciseEditEffect
    data object Deleted : ExerciseEditEffect
    data object Back : ExerciseEditEffect
}
