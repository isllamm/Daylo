package app.daylo.feature.workout.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.workout.domain.model.Exercise
import app.daylo.feature.workout.domain.rules.Progress
import app.daylo.feature.workout.domain.rules.WorkoutRules
import app.daylo.feature.workout.domain.usecase.ObserveExerciseSetsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveExercisesUseCase
import app.daylo.feature.workout.domain.usecase.ObserveOpenWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.ObserveRecentWorkoutsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveWorkoutSetsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveWorkoutTemplatesUseCase
import app.daylo.feature.workout.domain.usecase.StartRoutinePresetUseCase
import app.daylo.feature.workout.domain.usecase.StartWorkoutUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutStore(
    private val observeExercises: ObserveExercisesUseCase,
    private val observeRecentWorkouts: ObserveRecentWorkoutsUseCase,
    private val observeOpenWorkout: ObserveOpenWorkoutUseCase,
    private val observeWorkoutSets: ObserveWorkoutSetsUseCase,
    private val observeExerciseSets: ObserveExerciseSetsUseCase,
    private val observeTemplates: ObserveWorkoutTemplatesUseCase,
    private val startWorkout: StartWorkoutUseCase,
    private val startRoutinePreset: StartRoutinePresetUseCase,
    private val clock: AppClock,
) : BaseUdfStore<WorkoutState, WorkoutIntent, WorkoutEffect>(WorkoutState()) {

    private val chosen = MutableStateFlow<Long?>(null)

    override fun onStart(scope: CoroutineScope) {
        scope.launch {
            combine(observeExercises(), observeRecentWorkouts(WorkoutRules.RECENT_WORKOUTS), observeOpen()) { exercises, recent, open ->
                { state: WorkoutState -> state.copy(loading = false, exercises = exercises, recent = recent, open = open) }
            }.collect { change -> reduce(change) }
        }
        scope.launch {
            observeTemplates().collect { list -> reduce { copy(templates = list) } }
        }
        scope.launch {
            combine(chosen, observeExercises()) { id, exercises ->
                val done = exercises.filter { it.setCount > 0 }
                // The chosen exercise, or the one done most recently.
                done.firstOrNull { it.id == id } ?: done.firstOrNull()
            }
                .distinctUntilChanged()
                .flatMapLatest { exercise -> chartOf(exercise) }
                .collect { (id, chart) -> reduce { copy(chartExerciseId = id, chart = chart) } }
        }
    }

    private fun observeOpen(): Flow<OpenWorkout?> = observeOpenWorkout().flatMapLatest { workout ->
        if (workout == null) {
            flowOf(null)
        } else {
            observeWorkoutSets(workout.id).map { sets -> OpenWorkout(workout.id, workout.startedAt, sets.size) }
        }
    }

    private fun chartOf(exercise: Exercise?): Flow<Pair<Long?, List<Int>>> {
        if (exercise == null) return flowOf(null to emptyList())
        val today = clock.today()
        val zone = clock.timeZone()
        return observeExerciseSets(exercise.id, Progress.since(today, zone)).map { sets ->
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
            is WorkoutIntent.StartPreset -> {
                if (state.value.starting) return
                reduce { copy(starting = true) }
                val id = try {
                    startRoutinePreset(intent.exercises)
                } finally {
                    reduce { copy(starting = false) }
                }
                send(WorkoutEffect.OpenLog(id))
            }
            is WorkoutIntent.StartTemplate -> {
                val template = state.value.templates.firstOrNull { it.id == intent.templateId } ?: return
                val byId = state.value.exercises.associateBy { it.id }
                val preset = template.exerciseIds.mapNotNull { byId[it]?.let { ex -> ex.name to ex.type } }
                if (state.value.starting) return
                reduce { copy(starting = true) }
                val id = try {
                    startRoutinePreset(preset)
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

class WorkoutViewModel(store: WorkoutStore) :
    UdfViewModel<WorkoutState, WorkoutIntent, WorkoutEffect>(store)
