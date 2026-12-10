package app.daylo.feature.workout.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.workout.domain.Exercise
import app.daylo.feature.workout.domain.Progress
import app.daylo.feature.workout.domain.StartWorkout
import app.daylo.feature.workout.domain.WorkoutRepository
import app.daylo.feature.workout.domain.WorkoutRules
import app.daylo.feature.workout.domain.WorkoutSummary
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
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

@OptIn(ExperimentalCoroutinesApi::class)
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class WorkoutViewModel(
    private val repository: WorkoutRepository,
    private val startWorkout: StartWorkout,
    private val clock: AppClock,
) : MviViewModel<WorkoutState, WorkoutIntent, WorkoutEffect>(WorkoutState()) {

    private val chosen = MutableStateFlow<Long?>(null)

    init {
        viewModelScope.launch {
            combine(repository.observeExercises(), repository.observeRecent(WorkoutRules.RECENT_WORKOUTS), observeOpen()) { exercises, recent, open ->
                { state: WorkoutState -> state.copy(loading = false, exercises = exercises, recent = recent, open = open) }
            }.collect { change -> reduce(change) }
        }
        viewModelScope.launch {
            combine(chosen, repository.observeExercises()) { id, exercises ->
                val done = exercises.filter { it.setCount > 0 }
                // The chosen exercise, or the one done most recently.
                done.firstOrNull { it.id == id } ?: done.firstOrNull()
            }
                .distinctUntilChanged()
                .flatMapLatest { exercise -> chartOf(exercise) }
                .collect { (id, chart) -> reduce { copy(chartExerciseId = id, chart = chart) } }
        }
    }

    private fun observeOpen(): Flow<OpenWorkout?> = repository.observeOpen().flatMapLatest { workout ->
        if (workout == null) {
            flowOf(null)
        } else {
            repository.observeSets(workout.id).map { sets -> OpenWorkout(workout.id, workout.startedAt, sets.size) }
        }
    }

    private fun chartOf(exercise: Exercise?): Flow<Pair<Long?, List<Int>>> {
        if (exercise == null) return flowOf(null to emptyList())
        val today = clock.today()
        val zone = clock.timeZone()
        return repository.observeSetsOf(exercise.id, Progress.since(today, zone)).map { sets ->
            exercise.id to Progress.weeklyBest(sets, exercise.type, today, zone)
        }
    }

    override suspend fun handle(intent: WorkoutIntent) {
        when (intent) {
            WorkoutIntent.Start -> {
                if (state.value.starting) return
                reduce { copy(starting = true) }
                val id = try {
                    startWorkout()
                } finally {
                    reduce { copy(starting = false) }
                }
                send(WorkoutEffect.OpenLog(id))
            }
            is WorkoutIntent.ShowProgress -> chosen.value = intent.exerciseId
            is WorkoutIntent.OpenHistory -> send(WorkoutEffect.OpenHistory(intent.workoutId))
            WorkoutIntent.AddExercise -> send(WorkoutEffect.AddExercise)
            is WorkoutIntent.OpenExercise -> send(WorkoutEffect.OpenExercise(intent.exerciseId))
        }
    }
}
