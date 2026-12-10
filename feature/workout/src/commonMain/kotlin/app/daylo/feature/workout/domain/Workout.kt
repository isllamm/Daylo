package app.daylo.feature.workout.domain

import app.daylo.core.common.AppClock
import app.daylo.core.common.AppConfig
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What a set of this exercise counts: reps with a weight, reps only, or time held. */
enum class ExerciseType { Weight, Reps, Time }

data class Exercise(
    val id: Long,
    val name: String,
    val type: ExerciseType,
    /** When its last set was done; null when never. */
    val lastDone: Instant? = null,
    val setCount: Int = 0,
)

/** The numbers of one set. Which of them count depends on the exercise type. */
data class SetAmount(val reps: Int = 0, val weightGrams: Int = 0, val seconds: Int = 0) {
    /** Keeps only the numbers [type] uses, so nothing stale is stored. */
    fun cleanFor(type: ExerciseType): SetAmount = when (type) {
        ExerciseType.Weight -> SetAmount(reps = reps, weightGrams = weightGrams)
        ExerciseType.Reps -> SetAmount(reps = reps)
        ExerciseType.Time -> SetAmount(seconds = seconds)
    }
}

data class LoggedSet(
    val id: Long,
    val workoutId: Long,
    val exerciseId: Long,
    val amount: SetAmount,
    val doneAt: Instant,
)

/** A workout is open (still being logged) until it has an end. */
data class Workout(val id: Long, val startedAt: Instant, val endedAt: Instant?)

/** A finished workout for the history list. [exerciseNames] are in the order they were first done. */
data class WorkoutSummary(
    val id: Long,
    val startedAt: Instant,
    val endedAt: Instant,
    val exerciseNames: List<String>,
    val setCount: Int,
)

enum class ExerciseError { NameMissing, NameTaken }

interface WorkoutRepository {
    /** Every exercise, the most recently done first, then never-done ones by name. */
    fun observeExercises(): Flow<List<Exercise>>
    suspend fun exercise(id: Long): Exercise?
    /** The exercise with this name, ignoring case; null when there is none. */
    suspend fun exerciseNamed(name: String): Exercise?
    suspend fun saveExercise(id: Long?, name: String, type: ExerciseType): Long
    /** Also removes the exercise's sets, and any finished workout left with no sets. */
    suspend fun deleteExercise(id: Long)

    fun observeOpen(): Flow<Workout?>
    suspend fun open(): Workout?
    suspend fun start(at: Instant): Long
    suspend fun finish(id: Long, at: Instant)
    suspend fun deleteWorkout(id: Long)
    fun observeWorkout(id: Long): Flow<Workout?>
    suspend fun workout(id: Long): Workout?
    fun observeRecent(limit: Int): Flow<List<WorkoutSummary>>

    fun observeSets(workoutId: Long): Flow<List<LoggedSet>>
    fun observeSetsOf(exerciseId: Long, since: Instant): Flow<List<LoggedSet>>
    suspend fun lastSet(exerciseId: Long): LoggedSet?
    suspend fun lastSetIn(workoutId: Long): LoggedSet?
    suspend fun addSet(workoutId: Long, exerciseId: Long, type: ExerciseType, amount: SetAmount, at: Instant): Long
    suspend fun deleteSet(id: Long)

    /** How long the rest timer runs after each set. */
    val restSeconds: Flow<Int>
    suspend fun setRestSeconds(seconds: Int)
}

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

/** Starts a workout, or goes back to the open one. One left open for hours is ended first. */
@Inject
class StartWorkout(private val repository: WorkoutRepository, private val clock: AppClock) {
    suspend operator fun invoke(): Long {
        val now = clock.now()
        val open = repository.open()
        if (open != null) {
            val last = repository.lastSetIn(open.id)?.doneAt
            if (!WorkoutRules.isForgotten(open, last, now)) return open.id
            close(open, last, now)
        }
        return repository.start(now)
    }

    private suspend fun close(workout: Workout, lastSetAt: Instant?, now: Instant) {
        if (lastSetAt == null) {
            repository.deleteWorkout(workout.id)
        } else {
            repository.finish(workout.id, WorkoutRules.endOf(workout, lastSetAt, now))
        }
    }
}

/** Ends a workout. One with no sets is not kept. Returns false when it was dropped. */
@Inject
class FinishWorkout(private val repository: WorkoutRepository, private val clock: AppClock) {
    suspend operator fun invoke(workoutId: Long): Boolean {
        val last = repository.lastSetIn(workoutId)?.doneAt
        if (last == null) {
            repository.deleteWorkout(workoutId)
            return false
        }
        val workout = repository.workout(workoutId) ?: return false
        repository.finish(workoutId, WorkoutRules.endOf(workout, last, clock.now()))
        return true
    }
}

/** Saves a set when its numbers make sense for the exercise. Returns the new set's id, or null. */
@Inject
class LogSet(private val repository: WorkoutRepository, private val clock: AppClock) {
    suspend operator fun invoke(workoutId: Long, exercise: Exercise, amount: SetAmount): Long? {
        val clean = amount.cleanFor(exercise.type)
        if (!WorkoutRules.isValid(exercise.type, clean)) return null
        return repository.addSet(workoutId, exercise.id, exercise.type, clean, clock.now())
    }
}

/** Checks and saves an exercise. Its type can't change once it has sets, so old sets keep their meaning. */
@Inject
class SaveExercise(private val repository: WorkoutRepository) {
    suspend fun check(id: Long?, name: String): Set<ExerciseError> {
        val clean = name.trim()
        if (clean.isEmpty()) return setOf(ExerciseError.NameMissing)
        val same = repository.exerciseNamed(clean)
        return if (same != null && same.id != id) setOf(ExerciseError.NameTaken) else emptySet()
    }

    sealed interface Result {
        data class Saved(val id: Long) : Result
        data class Invalid(val errors: Set<ExerciseError>) : Result
    }

    suspend operator fun invoke(id: Long?, name: String, type: ExerciseType): Result {
        val errors = check(id, name)
        if (errors.isNotEmpty()) return Result.Invalid(errors)
        val existing = id?.let { repository.exercise(it) }
        val keptType = if (existing != null && existing.setCount > 0) existing.type else type
        return Result.Saved(repository.saveExercise(existing?.id, name.trim().take(WorkoutRules.NAME_MAX), keptType))
    }
}
