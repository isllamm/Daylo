package app.daylo.feature.workout.presentation

import androidx.lifecycle.viewModelScope
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.workout.domain.Workout
import app.daylo.feature.workout.domain.WorkoutRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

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

/** One past workout: every set, by exercise. */
@AssistedInject
class WorkoutDetailViewModel(
    @Assisted private val workoutId: Long,
    private val repository: WorkoutRepository,
) : MviViewModel<WorkoutDetailState, WorkoutDetailIntent, WorkoutDetailEffect>(WorkoutDetailState()) {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class, binding = binding<ManualViewModelAssistedFactory>())
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(workoutId: Long): WorkoutDetailViewModel
    }

    init {
        viewModelScope.launch {
            combine(repository.observeWorkout(workoutId), repository.observeSets(workoutId), repository.observeExercises()) { workout, sets, exercises ->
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
                repository.deleteWorkout(workoutId)
                send(WorkoutDetailEffect.Deleted)
            }
            WorkoutDetailIntent.Back -> send(WorkoutDetailEffect.Back)
        }
    }
}
