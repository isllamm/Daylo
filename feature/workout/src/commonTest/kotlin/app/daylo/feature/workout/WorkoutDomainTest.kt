package app.daylo.feature.workout

import app.daylo.core.testing.TestAppClock
import app.daylo.feature.workout.domain.Exercise
import app.daylo.feature.workout.domain.ExerciseError
import app.daylo.feature.workout.domain.ExerciseType
import app.daylo.feature.workout.domain.FinishWorkout
import app.daylo.feature.workout.domain.LogSet
import app.daylo.feature.workout.domain.LoggedSet
import app.daylo.feature.workout.domain.Progress
import app.daylo.feature.workout.domain.SaveExercise
import app.daylo.feature.workout.domain.SetAmount
import app.daylo.feature.workout.domain.StartWorkout
import app.daylo.feature.workout.domain.WorkoutRules
import app.daylo.feature.workout.presentation.KgInput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class WorkoutDomainTest {
    // Thursday 10 December 2026, 18:00.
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
            set(LocalDate(2026, 10, 17), 99_000), // Before the 8 weeks: left out.
            set(LocalDate(2026, 10, 18), 60_000), // First day of the first week.
            set(LocalDate(2026, 11, 30), 65_000),
            set(LocalDate(2026, 12, 2), 67_500), // Same week: the best one counts.
            set(LocalDate(2026, 12, 9), 70_000),
        )
        val weeks = Progress.weeklyBest(sets, ExerciseType.Weight, today, TimeZone.UTC)
        assertEquals(listOf(60_000, 0, 0, 0, 0, 0, 67_500, 70_000), weeks)
        assertEquals(LocalDate(2026, 10, 18).atStartOfDayIn(TimeZone.UTC), Progress.since(today, TimeZone.UTC))
    }

    @Test
    fun setsKeepOnlyTheNumbersTheirTypeUses() = runTest {
        val log = LogSet(repository, clock)
        val plank = Exercise(1, "Plank", ExerciseType.Time)
        val pushUp = Exercise(2, "Push-up", ExerciseType.Reps)
        val bench = Exercise(3, "Bench", ExerciseType.Weight)
        assertNull(log(1, plank, SetAmount(reps = 10, weightGrams = 20_000, seconds = 0)), "a hold needs seconds")
        assertNull(log(1, pushUp, SetAmount(reps = 0)), "reps must be at least 1")
        assertNull(log(1, bench, SetAmount(reps = 5, weightGrams = 1_000_001)), "no weight over a tonne")

        log(1, plank, SetAmount(reps = 10, seconds = 45))
        log(1, bench, SetAmount(reps = 5, weightGrams = 0, seconds = 9)) // An empty bar is fine.
        assertEquals(listOf(SetAmount(seconds = 45), SetAmount(reps = 5)), repository.sets.value.map { it.amount })
    }

    @Test
    fun startGoesBackToTheOpenWorkoutUnlessItWasForgotten() = runTest {
        val start = StartWorkout(repository, clock)
        val first = start()
        assertEquals(first, start(), "the same workout carries on")

        repository.addSet(first, 1, ExerciseType.Reps, SetAmount(reps = 10), clock.instant)
        val lastSet = clock.instant
        clock.instant += 7.hours
        val second = start()
        assertNotEquals(first, second)
        // The forgotten one ended a few minutes after its last set, not seven hours later.
        assertEquals(lastSet + WorkoutRules.AFTER_LAST_SET, repository.workout(first)?.endedAt)

        // A forgotten workout with no sets is simply dropped.
        clock.instant += 7.hours
        start()
        assertNull(repository.workout(second))
    }

    @Test
    fun finishingKeepsTrueLengthsAndDropsEmptyWorkouts() = runTest {
        val start = StartWorkout(repository, clock)
        val finish = FinishWorkout(repository, clock)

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
        val save = SaveExercise(repository)
        assertEquals(SaveExercise.Result.Invalid(setOf(ExerciseError.NameMissing)), save(null, "  ", ExerciseType.Weight))
        val bench = (save(null, " Bench press ", ExerciseType.Weight) as SaveExercise.Result.Saved).id
        assertEquals("Bench press", repository.exercise(bench)?.name)
        assertEquals(SaveExercise.Result.Invalid(setOf(ExerciseError.NameTaken)), save(null, "bench PRESS", ExerciseType.Reps))
        // Renaming itself, or changing case, is fine.
        assertEquals(SaveExercise.Result.Saved(bench), save(bench, "Bench Press", ExerciseType.Weight))
    }

    @Test
    fun theTypeStaysOnceThereAreSets() = runTest {
        val save = SaveExercise(repository)
        val id = (save(null, "Dips", ExerciseType.Weight) as SaveExercise.Result.Saved).id
        save(id, "Dips", ExerciseType.Reps)
        assertEquals(ExerciseType.Reps, repository.exercise(id)?.type, "no sets yet: the type can change")

        repository.addSet(1, id, ExerciseType.Reps, SetAmount(reps = 12), clock.instant)
        save(id, "Dips", ExerciseType.Time)
        assertEquals(ExerciseType.Reps, repository.exercise(id)?.type)
    }

    @Test
    fun weightBoxReadsAnyDigitsAndWritesShortText() {
        assertEquals(62_500, KgInput.parse("62.5"))
        assertEquals(62_500, KgInput.parse("٦٢٫٥"))
        assertEquals(1_250, KgInput.parse("1,25"))
        assertEquals(60_000, KgInput.parse(" 60 "))
        assertEquals(500, KgInput.parse(".5"))
        assertNull(KgInput.parse(""))
        assertNull(KgInput.parse("6.2.5"))
        assertNull(KgInput.parse("1.2345"))
        assertNull(KgInput.parse("abc"))
        assertEquals("62.5", KgInput.text(62_500, "en"))
        assertEquals("60", KgInput.text(60_000, "en"))
        assertEquals("1.25", KgInput.text(1_250, "en"))
        assertEquals("", KgInput.text(-1, "en"))
    }
}
