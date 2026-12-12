package app.daylo.feature.workout.domain.rules

import app.daylo.core.common.AppConfig
import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.model.LoggedSet
import app.daylo.feature.workout.domain.model.SetAmount
import app.daylo.feature.workout.domain.model.Workout
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

object WorkoutRules {
    val REPS = 1..999
    const val REPS_STEP = 1
    val WEIGHT_GRAMS = 0..1_000_000
    const val WEIGHT_STEP_GRAMS = 2_500
    val SECONDS = 1..36_000
    const val SECONDS_STEP = 5
    val REST_SECONDS = 15..600
    const val REST_STEP = 15
    const val DEFAULT_REST = 90
    const val NAME_MAX = 60
    const val RECENT_WORKOUTS = 20

    /** A workout left open this long after its last set ends at that set, plus [AFTER_LAST_SET]. */
    val FORGOTTEN_AFTER = 6.hours
    val AFTER_LAST_SET = 5.minutes

    /** What a new exercise starts with before it has a set. */
    fun startingAmount(type: ExerciseType): SetAmount = when (type) {
        ExerciseType.Weight -> SetAmount(reps = 10, weightGrams = 20_000)
        ExerciseType.Reps -> SetAmount(reps = 10)
        ExerciseType.Time -> SetAmount(seconds = 30)
    }

    fun isValid(type: ExerciseType, amount: SetAmount): Boolean = when (type) {
        ExerciseType.Weight -> amount.reps in REPS && amount.weightGrams in WEIGHT_GRAMS
        ExerciseType.Reps -> amount.reps in REPS
        ExerciseType.Time -> amount.seconds in SECONDS
    }

    /** The number progress follows: the heaviest weight, the most reps or the longest hold. */
    fun score(type: ExerciseType, amount: SetAmount): Int = when (type) {
        ExerciseType.Weight -> amount.weightGrams
        ExerciseType.Reps -> amount.reps
        ExerciseType.Time -> amount.seconds
    }

    /**
     * When a workout ends. Tapping Finish right after the last set ends it now; a workout
     * left open for hours ends shortly after its last set, so its length stays true.
     */
    fun endOf(workout: Workout, lastSetAt: Instant?, now: Instant): Instant {
        val last = lastSetAt ?: return now
        val latest = last + AFTER_LAST_SET
        return if (now > latest) latest else now
    }

    /** True when a workout was left open so long that Start should begin a new one. */
    fun isForgotten(workout: Workout, lastSetAt: Instant?, now: Instant): Boolean =
        now - (lastSetAt ?: workout.startedAt) > FORGOTTEN_AFTER
}

object Progress {
    const val WEEKS = 8

    /** The first day of the week [date] is in. The week starts on Sunday (AppConfig). */
    fun weekStart(date: LocalDate): LocalDate {
        val back = (date.dayOfWeek.ordinal - AppConfig.firstDayOfWeek.ordinal + 7) % 7
        return date.minus(back, DateTimeUnit.DAY)
    }

    /** Where the chart's first week starts. */
    fun since(today: LocalDate, zone: TimeZone, weeks: Int = WEEKS): Instant =
        weekStart(today).minus((weeks - 1) * 7, DateTimeUnit.DAY).atStartOfDayIn(zone)

    /** The best set of each of the last [weeks] weeks, oldest first. 0 means nothing that week. */
    fun weeklyBest(sets: List<LoggedSet>, type: ExerciseType, today: LocalDate, zone: TimeZone, weeks: Int = WEEKS): List<Int> {
        val first = weekStart(today).minus((weeks - 1) * 7, DateTimeUnit.DAY)
        val best = IntArray(weeks)
        sets.forEach { set ->
            val days = first.daysUntil(set.doneAt.toLocalDateTime(zone).date)
            if (days < 0) return@forEach
            val week = days / 7
            if (week < weeks) best[week] = maxOf(best[week], WorkoutRules.score(type, set.amount))
        }
        return best.toList()
    }
}
