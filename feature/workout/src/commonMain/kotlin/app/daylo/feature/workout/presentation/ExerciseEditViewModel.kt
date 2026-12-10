package app.daylo.feature.workout.presentation

import androidx.lifecycle.viewModelScope
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.workout.domain.ExerciseError
import app.daylo.feature.workout.domain.ExerciseType
import app.daylo.feature.workout.domain.SaveExercise
import app.daylo.feature.workout.domain.WorkoutRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.launch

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

@AssistedInject
class ExerciseEditViewModel(
    @Assisted private val exerciseId: Long?,
    private val repository: WorkoutRepository,
    private val saveExercise: SaveExercise,
) : MviViewModel<ExerciseEditState, ExerciseEditIntent, ExerciseEditEffect>(ExerciseEditState(isNew = exerciseId == null)) {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class, binding = binding<ManualViewModelAssistedFactory>())
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(exerciseId: Long?): ExerciseEditViewModel
    }

    init {
        if (exerciseId == null) reduce { copy(loading = false) } else viewModelScope.launch { load(exerciseId) }
    }

    private suspend fun load(id: Long) {
        val exercise = repository.exercise(id)
        reduce {
            if (exercise == null) {
                copy(loading = false, isNew = true)
            } else {
                copy(
                    loading = false,
                    formVersion = formVersion + 1,
                    name = exercise.name,
                    type = exercise.type,
                    setCount = exercise.setCount,
                )
            }
        }
    }

    override suspend fun handle(intent: ExerciseEditIntent) {
        when (intent) {
            is ExerciseEditIntent.Name -> {
                reduce { copy(name = intent.text) }
                // Once errors show, they update as you type, so they go away when fixed.
                if (state.value.errors.isNotEmpty()) {
                    val errors = saveExercise.check(exerciseId, intent.text)
                    reduce { copy(errors = errors) }
                }
            }
            is ExerciseEditIntent.Type -> reduce { if (typeLocked) this else copy(type = intent.type) }
            ExerciseEditIntent.Save -> save()
            ExerciseEditIntent.Delete -> reduce { copy(confirmDelete = true) }
            ExerciseEditIntent.CancelDelete -> reduce { copy(confirmDelete = false) }
            ExerciseEditIntent.ConfirmDelete -> {
                if (exerciseId == null) return
                repository.deleteExercise(exerciseId)
                send(ExerciseEditEffect.Deleted)
            }
            ExerciseEditIntent.Back -> send(ExerciseEditEffect.Back)
        }
    }

    private suspend fun save() {
        val current = state.value
        if (current.saving || current.loading) return
        reduce { copy(saving = true) }
        val result = try {
            saveExercise(exerciseId, current.name, current.type)
        } finally {
            reduce { copy(saving = false) }
        }
        when (result) {
            is SaveExercise.Result.Saved -> send(ExerciseEditEffect.Saved)
            is SaveExercise.Result.Invalid -> reduce { copy(errors = result.errors) }
        }
    }
}
