package app.daylo.feature.workout.presentation

import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.workout.domain.Exercise
import app.daylo.feature.workout.domain.ExerciseType
import app.daylo.feature.workout.domain.FinishWorkout
import app.daylo.feature.workout.domain.LogSet
import app.daylo.feature.workout.domain.LoggedSet
import app.daylo.feature.workout.domain.SetAmount
import app.daylo.feature.workout.domain.WorkoutRepository
import app.daylo.feature.workout.domain.WorkoutRules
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
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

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
    /** [kept] is false when the workout had no sets and was dropped. */
    data class Finished(val kept: Boolean) : WorkoutLogEffect
    data object NewExercise : WorkoutLogEffect
    data object Back : WorkoutLogEffect
}

/** The weight box is empty or holds something that is not a weight. */
private const val NO_WEIGHT = -1

@AssistedInject
class WorkoutLogViewModel(
    @Assisted private val workoutId: Long,
    private val repository: WorkoutRepository,
    private val logSet: LogSet,
    private val finishWorkout: FinishWorkout,
    private val clock: AppClock,
) : MviViewModel<WorkoutLogState, WorkoutLogIntent, WorkoutLogEffect>(WorkoutLogState()) {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class, binding = binding<ManualViewModelAssistedFactory>())
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(workoutId: Long): WorkoutLogViewModel
    }

    /** Exercise ids seen so far; one that appears later was just added, so it gets chosen. */
    private var known: Set<Long>? = null

    init {
        viewModelScope.launch { load() }
        viewModelScope.launch { repository.restSeconds.collect { seconds -> reduce { copy(restSeconds = seconds) } } }
    }

    private suspend fun load() {
        val workout = repository.workout(workoutId)
        if (workout == null || workout.endedAt != null) {
            reduce { copy(loading = false, gone = true) }
            return
        }
        reduce { copy(startedAt = workout.startedAt) }
        combine(repository.observeExercises(), repository.observeSets(workoutId)) { exercises, sets -> exercises to sets }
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
        val last = repository.lastSet(exerciseId)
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
                val same = repository.exerciseNamed(intent.name)
                if (same != null) choose(same.id) else repository.saveExercise(null, intent.name.trim(), intent.type)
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
        val id = try {
            logSet(workoutId, exercise, current.amount)
        } finally {
            reduce { copy(saving = false) }
        }
        if (id == null) return
        val last = repository.lastSet(exercise.id)
        reduce { copy(lastSet = last, restUntil = clock.now() + restSeconds.seconds) }
        send(WorkoutLogEffect.SetLogged)
    }

    private suspend fun deleteSet(setId: Long) {
        repository.deleteSet(setId)
        val selected = state.value.selectedId ?: return
        // Repeat must not copy a set that is gone.
        val last = repository.lastSet(selected)
        reduce { if (selectedId == selected) copy(lastSet = last) else this }
    }

    /** Changes the rest length for every next set, and moves a running rest by the same amount. */
    private suspend fun changeRest(by: Int) {
        val next = (state.value.restSeconds + by).coerceIn(WorkoutRules.REST_SECONDS)
        val moved = next - state.value.restSeconds
        reduce { copy(restSeconds = next, restUntil = restUntil?.plus(moved.seconds)) }
        repository.setRestSeconds(next)
    }
}
