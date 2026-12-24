package app.daylo.feature.workout.domain.rules

import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.model.LoggedSet
import app.daylo.feature.workout.domain.model.SetAmount
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class PrDetectorTest {
    private val t = Instant.fromEpochMilliseconds(1_000L)

    @Test
    fun detectsWeightAndRepsPersonalRecords() {
        val prior = listOf(LoggedSet(1, 1, 1, SetAmount(reps = 8, weightGrams = 60_000), t))
        // First set ever is not flagged as a PR.
        assertFalse(PrDetector.isNewPr(SetAmount(reps = 8, weightGrams = 60_000), emptyList(), ExerciseType.Weight))
        // Same weight and reps is not a PR.
        assertFalse(PrDetector.isNewPr(SetAmount(reps = 8, weightGrams = 60_000), prior, ExerciseType.Weight))
        // Heavier weight IS a PR.
        assertTrue(PrDetector.isNewPr(SetAmount(reps = 5, weightGrams = 62_500), prior, ExerciseType.Weight))
        // Same top weight with more reps IS a PR.
        assertTrue(PrDetector.isNewPr(SetAmount(reps = 10, weightGrams = 60_000), prior, ExerciseType.Weight))
    }

    @Test
    fun detectsRepsAndTimePersonalRecords() {
        val priorReps = listOf(LoggedSet(1, 1, 2, SetAmount(reps = 12), t))
        assertTrue(PrDetector.isNewPr(SetAmount(reps = 15), priorReps, ExerciseType.Reps))
        assertFalse(PrDetector.isNewPr(SetAmount(reps = 12), priorReps, ExerciseType.Reps))

        val priorTime = listOf(LoggedSet(1, 1, 3, SetAmount(seconds = 60), t))
        assertTrue(PrDetector.isNewPr(SetAmount(seconds = 75), priorTime, ExerciseType.Time))
        assertFalse(PrDetector.isNewPr(SetAmount(seconds = 45), priorTime, ExerciseType.Time))
    }
}
