package app.daylo.feature.workout.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.workout.domain.model.Exercise
import app.daylo.feature.workout.domain.model.LoggedSet
import app.daylo.feature.workout.domain.rules.WorkoutRules
import app.daylo.feature.workout.domain.usecase.DeleteSetUseCase
import app.daylo.feature.workout.domain.usecase.FinishWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.GetLastSetUseCase
import app.daylo.feature.workout.domain.usecase.GetOrCreateSuggestedExerciseUseCase
import app.daylo.feature.workout.domain.usecase.GetWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.IsPersonalRecordUseCase
import app.daylo.feature.workout.domain.usecase.LogSetUseCase
import app.daylo.feature.workout.domain.usecase.ObserveExercisesUseCase
import app.daylo.feature.workout.domain.usecase.ObserveRestSecondsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveWorkoutSetsUseCase
import app.daylo.feature.workout.domain.usecase.SetRestSecondsUseCase
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** The weight box is empty or holds something that is not a weight. */
private const val NO_WEIGHT = -1

class WorkoutLogStore(
    private val workoutId: Long,
    private val getWorkout: GetWorkoutUseCase,
    private val observeExercises: ObserveExercisesUseCase,
    private val observeWorkoutSets: ObserveWorkoutSetsUseCase,
    private val getLastSet: GetLastSetUseCase,
    private val getOrCreateSuggestedExercise: GetOrCreateSuggestedExerciseUseCase,
    private val logSet: LogSetUseCase,
    private val isPersonalRecord: IsPersonalRecordUseCase,
    private val deleteSetUseCase: DeleteSetUseCase,
    private val finishWorkout: FinishWorkoutUseCase,
    private val observeRestSeconds: ObserveRestSecondsUseCase,
    private val setRestSeconds: SetRestSecondsUseCase,
    private val clock: AppClock,
) : BaseUdfStore<WorkoutLogState, WorkoutLogIntent, WorkoutLogEffect>(WorkoutLogState()) {

    /** Exercise ids seen so far; one that appears later was just added, so it gets chosen. */
    private var known: Set<Long>? = null

    override fun onStart(scope: CoroutineScope) {
        scope.launch { load() }
        scope.launch { observeRestSeconds().collect { seconds -> reduce { copy(restSeconds = seconds) } } }
    }

    private suspend fun load() {
        val workout = getWorkout(workoutId)
        if (workout == null || workout.endedAt != null) {
            reduce { copy(loading = false, gone = true) }
            return
        }
        reduce { copy(startedAt = workout.startedAt) }
        combine(observeExercises(), observeWorkoutSets(workoutId)) { exercises, sets -> exercises to sets }
            .collect { (exercises, sets) -> update(exercises, sets) }
    }

    private suspend fun update(exercises: List<Exercise>, sets: List<LoggedSet>) {
        val before = known
        known = exercises.mapTo(mutableSetOf()) { it.id }
        val added = before?.let { old -> exercises.firstOrNull { it.id !in old } }
        reduce { copy(loading = false, exercises = exercises, sets = sets) }

        val current = state.value.selectedId
        val stillThere = current != null && exercises.any { it.id == current }
        val pick = when {
            added != null -> added.id
            stillThere -> null
            // First open: carry on with the exercise of the last set, or the last one ever done.
            else -> sets.lastOrNull()?.exerciseId ?: exercises.firstOrNull { it.lastDone != null }?.id
        }
        when {
            pick != null -> choose(pick)
            !stillThere && current != null -> reduce { copy(selectedId = null, lastSet = null) }
        }
    }

    private suspend fun choose(exerciseId: Long) {
        val exercise = state.value.exercises.firstOrNull { it.id == exerciseId } ?: return
        val last = getLastSet(exerciseId)
        reduce {
            copy(
                selectedId = exerciseId,
                lastSet = last,
                amount = last?.amount ?: WorkoutRules.startingAmount(exercise.type),
                amountVersion = amountVersion + 1,
            )
        }
    }

    override suspend fun handle(intent: WorkoutLogIntent) {
        when (intent) {
            is WorkoutLogIntent.Choose -> if (intent.exerciseId != state.value.selectedId) choose(intent.exerciseId)
            is WorkoutLogIntent.Reps -> reduce { copy(amount = amount.copy(reps = intent.reps.coerceIn(WorkoutRules.REPS))) }
            is WorkoutLogIntent.Weight -> reduce {
                copy(amount = amount.copy(weightGrams = intent.grams?.takeIf { it in WorkoutRules.WEIGHT_GRAMS } ?: NO_WEIGHT))
            }
            is WorkoutLogIntent.WeightStep -> reduce {
                val step = if (intent.up) WorkoutRules.WEIGHT_STEP_GRAMS else -WorkoutRules.WEIGHT_STEP_GRAMS
                val next = (amount.weightGrams.coerceAtLeast(0) + step).coerceIn(WorkoutRules.WEIGHT_GRAMS)
                copy(amount = amount.copy(weightGrams = next), amountVersion = amountVersion + 1)
            }
            is WorkoutLogIntent.Seconds -> reduce { copy(amount = amount.copy(seconds = intent.seconds.coerceIn(WorkoutRules.SECONDS))) }
            WorkoutLogIntent.Log -> log()
            is WorkoutLogIntent.DeleteSet -> deleteSet(intent.setId)
            WorkoutLogIntent.RestLonger -> changeRest(WorkoutRules.REST_STEP)
            WorkoutLogIntent.RestShorter -> changeRest(-WorkoutRules.REST_STEP)
            WorkoutLogIntent.SkipRest -> reduce { copy(restUntil = null) }
            WorkoutLogIntent.NewExercise -> send(WorkoutLogEffect.NewExercise)
            is WorkoutLogIntent.AddSuggested -> {
                val (id, existed) = getOrCreateSuggestedExercise(intent.name, intent.type)
                if (existed) choose(id)
            }
            WorkoutLogIntent.Finish -> reduce { copy(confirmFinish = true) }
            WorkoutLogIntent.CancelFinish -> reduce { copy(confirmFinish = false) }
            WorkoutLogIntent.ConfirmFinish -> {
                reduce { copy(confirmFinish = false, restUntil = null) }
                send(WorkoutLogEffect.Finished(kept = finishWorkout(workoutId)))
            }
            WorkoutLogIntent.Back -> send(WorkoutLogEffect.Back)
        }
    }

    private suspend fun log() {
        val current = state.value
        val exercise = current.selected ?: return
        if (!current.canLog) return
        reduce { copy(saving = true) }
        val isPr = isPersonalRecord(exercise.id, current.amount, exercise.type)
        val id = try {
            logSet(workoutId, exercise, current.amount)
        } finally {
            reduce { copy(saving = false) }
        }
        if (id == null) return
        val last = getLastSet(exercise.id)
        reduce {
            copy(
                lastSet = last,
                restUntil = clock.now() + restSeconds.seconds,
                lastLoggedWasPr = isPr,
                prPopToggle = if (isPr) !prPopToggle else prPopToggle,
            )
        }
        send(WorkoutLogEffect.SetLogged)
        if (isPr) send(WorkoutLogEffect.PersonalRecord)
    }

    private suspend fun deleteSet(setId: Long) {
        deleteSetUseCase(setId)
        val selected = state.value.selectedId ?: return
        // Repeat must not copy a set that is gone.
        val last = getLastSet(selected)
        reduce { if (selectedId == selected) copy(lastSet = last) else this }
    }

    /** Changes the rest length for every next set, and moves a running rest by the same amount. */
    private suspend fun changeRest(by: Int) {
        val next = (state.value.restSeconds + by).coerceIn(WorkoutRules.REST_SECONDS)
        val moved = next - state.value.restSeconds
        reduce { copy(restSeconds = next, restUntil = restUntil?.plus(moved.seconds)) }
        setRestSeconds(next)
    }
}

class WorkoutLogViewModel(store: WorkoutLogStore) :
    UdfViewModel<WorkoutLogState, WorkoutLogIntent, WorkoutLogEffect>(store)
