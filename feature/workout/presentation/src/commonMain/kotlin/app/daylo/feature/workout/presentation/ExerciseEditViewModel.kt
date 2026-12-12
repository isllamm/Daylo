package app.daylo.feature.workout.presentation

import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.workout.domain.usecase.DeleteExerciseUseCase
import app.daylo.feature.workout.domain.usecase.GetExerciseUseCase
import app.daylo.feature.workout.domain.usecase.SaveExerciseUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class ExerciseEditStore(
    private val exerciseId: Long?,
    private val getExercise: GetExerciseUseCase,
    private val saveExercise: SaveExerciseUseCase,
    private val deleteExercise: DeleteExerciseUseCase,
) : BaseUdfStore<ExerciseEditState, ExerciseEditIntent, ExerciseEditEffect>(ExerciseEditState(isNew = exerciseId == null)) {

    override fun onStart(scope: CoroutineScope) {
        if (exerciseId == null) {
            reduce { copy(loading = false) }
        } else {
            scope.launch { load(exerciseId) }
        }
    }

    private suspend fun load(id: Long) {
        val exercise = getExercise(id)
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
                deleteExercise(exerciseId)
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
            is SaveExerciseUseCase.Result.Saved -> send(ExerciseEditEffect.Saved)
            is SaveExerciseUseCase.Result.Invalid -> reduce { copy(errors = result.errors) }
        }
    }
}

class ExerciseEditViewModel(store: ExerciseEditStore) :
    UdfViewModel<ExerciseEditState, ExerciseEditIntent, ExerciseEditEffect>(store)
