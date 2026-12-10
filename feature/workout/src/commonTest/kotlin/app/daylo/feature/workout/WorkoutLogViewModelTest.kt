package app.daylo.feature.workout

import app.cash.turbine.test
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runViewModelTest
import app.daylo.feature.workout.domain.ExerciseType
import app.daylo.feature.workout.domain.FinishWorkout
import app.daylo.feature.workout.domain.LogSet
import app.daylo.feature.workout.domain.SetAmount
import app.daylo.feature.workout.domain.StartWorkout
import app.daylo.feature.workout.domain.WorkoutRules
import app.daylo.feature.workout.presentation.WorkoutEffect
import app.daylo.feature.workout.presentation.WorkoutIntent
import app.daylo.feature.workout.presentation.WorkoutLogEffect
import app.daylo.feature.workout.presentation.WorkoutLogIntent
import app.daylo.feature.workout.presentation.WorkoutLogViewModel
import app.daylo.feature.workout.presentation.WorkoutViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

class WorkoutLogViewModelTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 18, 0))
    private val repository = MemoryWorkouts()

    private suspend fun openLogger(): Pair<Long, WorkoutLogViewModel> {
        val workoutId = StartWorkout(repository, clock)()
        val viewModel = WorkoutLogViewModel(workoutId, repository, LogSet(repository, clock), FinishWorkout(repository, clock), clock)
        return workoutId to viewModel
    }

    @Test
    fun repeatingASetTakesTwoTaps() = runViewModelTest {
        val bench = repository.saveExercise(null, "Bench press", ExerciseType.Weight)
        val squat = repository.saveExercise(null, "Squat", ExerciseType.Weight)
        repository.addSet(0, bench, ExerciseType.Weight, SetAmount(reps = 8, weightGrams = 60_000), clock.instant - 7.days)
        repository.addSet(0, squat, ExerciseType.Weight, SetAmount(reps = 5, weightGrams = 80_000), clock.instant - 3.days)
        val (workoutId, viewModel) = openLogger()
        // The logger opens on the exercise done last.
        assertEquals(squat, viewModel.state.value.selectedId)

        // Tap 1: the exercise. Its last set is ready to repeat.
        viewModel.onIntent(WorkoutLogIntent.Choose(bench))
        assertTrue(viewModel.state.value.isRepeat)
        // Tap 2: repeat.
        viewModel.onIntent(WorkoutLogIntent.Log)
        val logged = repository.sets.value.filter { it.workoutId == workoutId }
        assertEquals(listOf(SetAmount(reps = 8, weightGrams = 60_000)), logged.map { it.amount })

        // The next one is a single tap.
        viewModel.onIntent(WorkoutLogIntent.Log)
        assertEquals(2, viewModel.state.value.sets.size)
        assertEquals("Bench press", viewModel.state.value.groups.single().exercise.name)
    }

    @Test
    fun changedNumbersLogANewSetThatRepeatsNext() = runViewModelTest {
        val bench = repository.saveExercise(null, "Bench press", ExerciseType.Weight)
        repository.addSet(0, bench, ExerciseType.Weight, SetAmount(reps = 8, weightGrams = 60_000), clock.instant - 7.days)
        val (_, viewModel) = openLogger()

        viewModel.onIntent(WorkoutLogIntent.WeightStep(up = true))
        assertEquals(62_500, viewModel.state.value.amount.weightGrams)
        assertFalse(viewModel.state.value.isRepeat, "the button now says Log set")
        viewModel.onIntent(WorkoutLogIntent.Log)
        assertTrue(viewModel.state.value.isRepeat, "62.5 kg is now the set to repeat")

        // A weight box that holds no number can't be logged.
        viewModel.onIntent(WorkoutLogIntent.Weight(null))
        assertFalse(viewModel.state.value.canLog)
        viewModel.onIntent(WorkoutLogIntent.Log)
        assertEquals(1, viewModel.state.value.sets.size)
    }

    @Test
    fun aSetStartsTheRestTimer() = runViewModelTest {
        repository.saveExercise(null, "Plank", ExerciseType.Time)
        val (_, viewModel) = openLogger()
        // Nothing was ever done, so nothing is picked yet.
        assertNull(viewModel.state.value.selectedId)
        viewModel.onIntent(WorkoutLogIntent.Choose(viewModel.state.value.exercises.single().id))
        assertEquals(SetAmount(seconds = 30), viewModel.state.value.amount)

        viewModel.onIntent(WorkoutLogIntent.Log)
        assertEquals(clock.instant + WorkoutRules.DEFAULT_REST.seconds, viewModel.state.value.restUntil)

        viewModel.onIntent(WorkoutLogIntent.RestLonger)
        assertEquals(clock.instant + (WorkoutRules.DEFAULT_REST + 15).seconds, viewModel.state.value.restUntil)
        assertEquals(WorkoutRules.DEFAULT_REST + 15, viewModel.state.value.restSeconds, "remembered for the next sets")

        viewModel.onIntent(WorkoutLogIntent.SkipRest)
        assertNull(viewModel.state.value.restUntil)
    }

    @Test
    fun aSuggestedOrNewExerciseIsPickedAtOnce() = runViewModelTest {
        val (_, viewModel) = openLogger()
        viewModel.onIntent(WorkoutLogIntent.AddSuggested("Push-up", ExerciseType.Reps))
        assertEquals("Push-up", viewModel.state.value.selected?.name)
        assertEquals(SetAmount(reps = 10), viewModel.state.value.amount)

        // Added on the exercise screen while the logger waits underneath.
        repository.saveExercise(null, "Dips", ExerciseType.Reps)
        assertEquals("Dips", viewModel.state.value.selected?.name)

        // A suggestion you already have is just picked, not added twice.
        viewModel.onIntent(WorkoutLogIntent.AddSuggested("push-up", ExerciseType.Reps))
        assertEquals("Push-up", viewModel.state.value.selected?.name)
        assertEquals(2, viewModel.state.value.exercises.size)
    }

    @Test
    fun deletingTheLastSetMeansRepeatCopiesTheOneBefore() = runViewModelTest {
        val rows = repository.saveExercise(null, "Row", ExerciseType.Reps)
        val (_, viewModel) = openLogger()
        viewModel.onIntent(WorkoutLogIntent.Choose(rows))
        viewModel.onIntent(WorkoutLogIntent.Log)
        viewModel.onIntent(WorkoutLogIntent.Reps(12))
        viewModel.onIntent(WorkoutLogIntent.Log)
        val second = viewModel.state.value.sets.last()

        viewModel.onIntent(WorkoutLogIntent.DeleteSet(second.id))
        assertEquals(SetAmount(reps = 10), viewModel.state.value.lastSet?.amount)
        assertEquals(1, viewModel.state.value.sets.size)
    }

    @Test
    fun finishingAsksFirstThenSaves() = runViewModelTest {
        val rows = repository.saveExercise(null, "Row", ExerciseType.Reps)
        val (workoutId, viewModel) = openLogger()
        viewModel.onIntent(WorkoutLogIntent.Choose(rows))
        viewModel.onIntent(WorkoutLogIntent.Log)

        viewModel.onIntent(WorkoutLogIntent.Finish)
        assertTrue(viewModel.state.value.confirmFinish)
        assertNull(repository.workout(workoutId)?.endedAt, "nothing ends before the second tap")
        viewModel.effects.test {
            assertEquals<WorkoutLogEffect>(WorkoutLogEffect.SetLogged, awaitItem())
            viewModel.onIntent(WorkoutLogIntent.ConfirmFinish)
            assertEquals<WorkoutLogEffect>(WorkoutLogEffect.Finished(kept = true), awaitItem())
        }
        assertEquals(clock.instant, repository.workout(workoutId)?.endedAt)
    }

    @Test
    fun theWorkoutPageShowsTheOpenWorkoutAndProgress() = runViewModelTest {
        val bench = repository.saveExercise(null, "Bench press", ExerciseType.Weight)
        repository.addSet(0, bench, ExerciseType.Weight, SetAmount(reps = 5, weightGrams = 60_000), clock.instant - 14.days)
        repository.addSet(0, bench, ExerciseType.Weight, SetAmount(reps = 5, weightGrams = 65_000), clock.instant - 1.days)
        val page = WorkoutViewModel(repository, StartWorkout(repository, clock), clock)
        assertEquals(bench, page.state.value.chartExerciseId)
        assertEquals(listOf(0, 0, 0, 0, 0, 60_000, 0, 65_000), page.state.value.chart)
        assertNull(page.state.value.open)

        page.effects.test {
            page.onIntent(WorkoutIntent.Start)
            val open = page.state.value.open!!
            assertEquals(0, open.setCount)
            assertEquals<WorkoutEffect>(WorkoutEffect.OpenLog(open.id), awaitItem())
        }
    }
}
