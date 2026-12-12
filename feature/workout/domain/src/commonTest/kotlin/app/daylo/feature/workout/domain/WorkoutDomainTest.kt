package app.daylo.feature.workout.domain

import app.daylo.core.testing.TestAppClock
import app.daylo.feature.workout.domain.model.Exercise
import app.daylo.feature.workout.domain.model.ExerciseError
import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.model.LoggedSet
import app.daylo.feature.workout.domain.model.SetAmount
import app.daylo.feature.workout.domain.rules.Progress
import app.daylo.feature.workout.domain.rules.WorkoutRules
import app.daylo.feature.workout.domain.usecase.FinishWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.LogSetUseCase
import app.daylo.feature.workout.domain.usecase.SaveExerciseUseCase
import app.daylo.feature.workout.domain.usecase.StartWorkoutUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

class WorkoutDomainTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 18, 0))
    private val repository = MemoryWorkouts()

    @Test
    fun weeksStartOnSundayAndEachKeepsItsBestSet() {
        val today = LocalDate(2026, 12, 10)
        assertEquals(LocalDate(2026, 12, 6), Progress.weekStart(today))
        assertEquals(LocalDate(2026, 12, 6), Progress.weekStart(LocalDate(2026, 12, 6)))
        assertEquals(LocalDate(2026, 12, 6), Progress.weekStart(LocalDate(2026, 12, 12)))

        fun set(day: LocalDate, grams: Int) =
            LoggedSet(0, 1, 1, SetAmount(reps = 5, weightGrams = grams), day.atStartOfDayIn(TimeZone.UTC) + 10.hours)
        val sets = listOf(
            set(LocalDate(2026, 10, 17), 99_000),
            set(LocalDate(2026, 10, 18), 60_000),
            set(LocalDate(2026, 11, 30), 65_000),
            set(LocalDate(2026, 12, 2), 67_500),
            set(LocalDate(2026, 12, 9), 70_000),
        )
        val weeks = Progress.weeklyBest(sets, ExerciseType.Weight, today, TimeZone.UTC)
        assertEquals(listOf(60_000, 0, 0, 0, 0, 0, 67_500, 70_000), weeks)
        assertEquals(LocalDate(2026, 10, 18).atStartOfDayIn(TimeZone.UTC), Progress.since(today, TimeZone.UTC))
    }

    @Test
    fun setsKeepOnlyTheNumbersTheirTypeUses() = runTest {
        val log = LogSetUseCase(repository, clock)
        val plank = Exercise(1, "Plank", ExerciseType.Time)
        val pushUp = Exercise(2, "Push-up", ExerciseType.Reps)
        val bench = Exercise(3, "Bench", ExerciseType.Weight)
        assertNull(log(1, plank, SetAmount(reps = 10, weightGrams = 20_000, seconds = 0)), "a hold needs seconds")
        assertNull(log(1, pushUp, SetAmount(reps = 0)), "reps must be at least 1")
        assertNull(log(1, bench, SetAmount(reps = 5, weightGrams = 1_000_001)), "no weight over a tonne")

        log(1, plank, SetAmount(reps = 10, seconds = 45))
        log(1, bench, SetAmount(reps = 5, weightGrams = 0, seconds = 9))
        assertEquals(listOf(SetAmount(seconds = 45), SetAmount(reps = 5)), repository.sets.value.map { it.amount })
    }

    @Test
    fun startGoesBackToTheOpenWorkoutUnlessItWasForgotten() = runTest {
        val start = StartWorkoutUseCase(repository, clock)
        val first = start()
        assertEquals(first, start(), "the same workout carries on")

        repository.addSet(first, 1, ExerciseType.Reps, SetAmount(reps = 10), clock.instant)
        val lastSet = clock.instant
        clock.instant += 7.hours
        val second = start()
        assertNotEquals(first, second)
        assertEquals(lastSet + WorkoutRules.AFTER_LAST_SET, repository.workout(first)?.endedAt)

        clock.instant += 7.hours
        start()
        assertNull(repository.workout(second))
    }

    @Test
    fun finishingKeepsTrueLengthsAndDropsEmptyWorkouts() = runTest {
        val start = StartWorkoutUseCase(repository, clock)
        val finish = FinishWorkoutUseCase(repository, clock)

        val empty = start()
        assertFalse(finish(empty))
        assertNull(repository.workout(empty))

        val real = start()
        repository.addSet(real, 1, ExerciseType.Reps, SetAmount(reps = 10), clock.instant + 2.minutes)
        clock.instant += 3.minutes
        assertTrue(finish(real))
        assertEquals(clock.instant, repository.workout(real)?.endedAt, "finished right away: ends now")
    }

    @Test
    fun exerciseNamesAreNeededAndUnique() = runTest {
        val save = SaveExerciseUseCase(repository)
        assertEquals(SaveExerciseUseCase.Result.Invalid(setOf(ExerciseError.NameMissing)), save(null, "  ", ExerciseType.Weight))
        val bench = (save(null, " Bench press ", ExerciseType.Weight) as SaveExerciseUseCase.Result.Saved).id
        assertEquals("Bench press", repository.exercise(bench)?.name)
        assertEquals(SaveExerciseUseCase.Result.Invalid(setOf(ExerciseError.NameTaken)), save(null, "bench PRESS", ExerciseType.Reps))
        assertEquals(SaveExerciseUseCase.Result.Saved(bench), save(bench, "Bench Press", ExerciseType.Weight))
    }

    @Test
    fun theTypeStaysOnceThereAreSets() = runTest {
        val save = SaveExerciseUseCase(repository)
        val id = (save(null, "Dips", ExerciseType.Weight) as SaveExerciseUseCase.Result.Saved).id
        save(id, "Dips", ExerciseType.Reps)
        assertEquals(ExerciseType.Reps, repository.exercise(id)?.type, "no sets yet: the type can change")

        repository.addSet(1, id, ExerciseType.Reps, SetAmount(reps = 12), clock.instant)
        save(id, "Dips", ExerciseType.Time)
        assertEquals(ExerciseType.Reps, repository.exercise(id)?.type)
    }
}
