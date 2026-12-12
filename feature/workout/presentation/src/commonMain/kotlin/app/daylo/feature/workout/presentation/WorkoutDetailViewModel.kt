package app.daylo.feature.workout.presentation

import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.workout.domain.usecase.DeleteWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.ObserveExercisesUseCase
import app.daylo.feature.workout.domain.usecase.ObserveWorkoutSetsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveWorkoutUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** One past workout: every set, by exercise. */
class WorkoutDetailStore(
    private val workoutId: Long,
    private val observeWorkout: ObserveWorkoutUseCase,
    private val observeWorkoutSets: ObserveWorkoutSetsUseCase,
    private val observeExercises: ObserveExercisesUseCase,
    private val deleteWorkout: DeleteWorkoutUseCase,
) : BaseUdfStore<WorkoutDetailState, WorkoutDetailIntent, WorkoutDetailEffect>(WorkoutDetailState()) {

    override fun onStart(scope: CoroutineScope) {
        scope.launch {
            combine(observeWorkout(workoutId), observeWorkoutSets(workoutId), observeExercises()) { workout, sets, exercises ->
                val byId = exercises.associateBy { it.id }
                val groups = sets.groupBy { it.exerciseId }.mapNotNull { (id, sets) -> byId[id]?.let { SetGroup(it, sets) } }
                workout to groups
            }.collect { (workout, groups) -> reduce { copy(loading = false, workout = workout, groups = groups) } }
        }
    }

    override suspend fun handle(intent: WorkoutDetailIntent) {
        when (intent) {
            WorkoutDetailIntent.Delete -> reduce { copy(confirmDelete = true) }
            WorkoutDetailIntent.CancelDelete -> reduce { copy(confirmDelete = false) }
            WorkoutDetailIntent.ConfirmDelete -> {
                deleteWorkout(workoutId)
                send(WorkoutDetailEffect.Deleted)
            }
            WorkoutDetailIntent.Back -> send(WorkoutDetailEffect.Back)
        }
    }
}

class WorkoutDetailViewModel(store: WorkoutDetailStore) :
    UdfViewModel<WorkoutDetailState, WorkoutDetailIntent, WorkoutDetailEffect>(store)
