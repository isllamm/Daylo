package app.daylo.feature.workout.domain.rules

import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.model.LoggedSet
import app.daylo.feature.workout.domain.model.SetAmount

/** Pure-Kotlin Personal Record (PR) detection across an exercise's logged history. */
object PrDetector {
    fun isNewPr(candidate: SetAmount, priorSets: List<LoggedSet>, type: ExerciseType): Boolean {
        if (priorSets.isEmpty()) return false
        val clean = candidate.cleanFor(type)
        val candidateScore = WorkoutRules.score(type, clean)
        val bestScore = priorSets.maxOf { WorkoutRules.score(type, it.amount.cleanFor(type)) }
        if (candidateScore > bestScore) return true
        if (type == ExerciseType.Weight && candidateScore == bestScore) {
            val bestRepsAtMaxWeight = priorSets
                .filter { it.amount.weightGrams == clean.weightGrams }
                .maxOfOrNull { it.amount.reps } ?: 0
            return clean.reps > bestRepsAtMaxWeight
        }
        return false
    }
}
