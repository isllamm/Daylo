package app.daylo.feature.workout.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.room3.withWriteTransaction
import app.daylo.core.common.AppClock
import app.daylo.core.database.AppDatabase
import app.daylo.core.database.workout.ExerciseEntity
import app.daylo.core.database.workout.ExerciseStats
import app.daylo.core.database.workout.WorkoutDao
import app.daylo.core.database.workout.WorkoutEntity
import app.daylo.core.database.workout.WorkoutSetEntity
import app.daylo.feature.workout.domain.Exercise
import app.daylo.feature.workout.domain.ExerciseType
import app.daylo.feature.workout.domain.LoggedSet
import app.daylo.feature.workout.domain.SetAmount
import app.daylo.feature.workout.domain.Workout
import app.daylo.feature.workout.domain.WorkoutRepository
import app.daylo.feature.workout.domain.WorkoutRules
import app.daylo.feature.workout.domain.WorkoutSummary
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class RoomWorkoutRepository(
    private val database: AppDatabase,
    private val dao: WorkoutDao,
    private val dataStore: DataStore<Preferences>,
    private val clock: AppClock,
) : WorkoutRepository {

    override fun observeExercises(): Flow<List<Exercise>> =
        dao.observeExercises().map { rows -> rows.map { it.toExercise() } }

    override suspend fun exercise(id: Long): Exercise? = dao.exercise(id)?.toExercise()

    override suspend fun exerciseNamed(name: String): Exercise? =
        dao.exerciseNamed(name.trim())?.let { dao.exercise(it.id) }?.toExercise()

    override suspend fun saveExercise(id: Long?, name: String, type: ExerciseType): Long {
        val now = clock.now().toEpochMilliseconds()
        val existing = id?.let { dao.exerciseRow(it) }
        if (existing == null) {
            return dao.insertExercise(ExerciseEntity(name = name, type = type.code, createdAt = now, updatedAt = now))
        }
        dao.updateExercise(existing.copy(name = name, type = type.code, updatedAt = now))
        return existing.id
    }

    override suspend fun deleteExercise(id: Long) = database.withWriteTransaction<Unit> {
        dao.deleteExercise(id)
        dao.deleteEmptyFinishedWorkouts()
    }

    override fun observeOpen(): Flow<Workout?> = dao.observeOpen().map { it?.toWorkout() }

    override suspend fun open(): Workout? = dao.open()?.toWorkout()

    override suspend fun start(at: Instant): Long =
        dao.insertWorkout(WorkoutEntity(startedAt = at.toEpochMilliseconds(), endedAt = null))

    override suspend fun finish(id: Long, at: Instant) = dao.finish(id, at.toEpochMilliseconds())

    override suspend fun deleteWorkout(id: Long) = dao.deleteWorkout(id)

    override fun observeWorkout(id: Long): Flow<Workout?> = dao.observeWorkout(id).map { it?.toWorkout() }

    override suspend fun workout(id: Long): Workout? = dao.workout(id)?.toWorkout()

    override fun observeRecent(limit: Int): Flow<List<WorkoutSummary>> =
        combine(dao.observeRecent(limit), dao.observeRecentNames(limit)) { rows, names ->
            val byWorkout = names.groupBy({ it.workoutId }, { it.name })
            rows.map { row ->
                WorkoutSummary(
                    id = row.id,
                    startedAt = Instant.fromEpochMilliseconds(row.startedAt),
                    endedAt = Instant.fromEpochMilliseconds(row.endedAt),
                    exerciseNames = byWorkout[row.id].orEmpty(),
                    setCount = row.setCount,
                )
            }
        }

    override fun observeSets(workoutId: Long): Flow<List<LoggedSet>> =
        dao.observeSets(workoutId).map { rows -> rows.map { it.toSet() } }

    override fun observeSetsOf(exerciseId: Long, since: Instant): Flow<List<LoggedSet>> =
        dao.observeSetsOf(exerciseId, since.toEpochMilliseconds()).map { rows -> rows.map { it.toSet() } }

    override suspend fun lastSet(exerciseId: Long): LoggedSet? = dao.lastSetOf(exerciseId)?.toSet()

    override suspend fun lastSetIn(workoutId: Long): LoggedSet? = dao.lastSetIn(workoutId)?.toSet()

    override suspend fun addSet(workoutId: Long, exerciseId: Long, type: ExerciseType, amount: SetAmount, at: Instant): Long =
        dao.insertSet(
            WorkoutSetEntity(
                workoutId = workoutId,
                exerciseId = exerciseId,
                // Only the numbers the type uses are stored; the rest stay empty.
                reps = amount.reps.takeIf { type != ExerciseType.Time },
                weightGrams = amount.weightGrams.takeIf { type == ExerciseType.Weight },
                seconds = amount.seconds.takeIf { type == ExerciseType.Time },
                doneAt = at.toEpochMilliseconds(),
            ),
        )

    override suspend fun deleteSet(id: Long) = dao.deleteSet(id)

    override val restSeconds: Flow<Int> = dataStore.data
        // A broken settings file falls back to the default instead of crashing.
        .catch { emit(emptyPreferences()) }
        .map { (it[REST_SECONDS] ?: WorkoutRules.DEFAULT_REST).coerceIn(WorkoutRules.REST_SECONDS) }
        .distinctUntilChanged()

    override suspend fun setRestSeconds(seconds: Int) {
        dataStore.edit { it[REST_SECONDS] = seconds.coerceIn(WorkoutRules.REST_SECONDS) }
    }

    private companion object {
        val REST_SECONDS = intPreferencesKey("workout_rest_seconds")
    }
}

private val ExerciseType.code: String
    get() = when (this) {
        ExerciseType.Weight -> "weight"
        ExerciseType.Reps -> "reps"
        ExerciseType.Time -> "time"
    }

private fun exerciseType(code: String): ExerciseType = when (code) {
    "reps" -> ExerciseType.Reps
    "time" -> ExerciseType.Time
    else -> ExerciseType.Weight
}

private fun ExerciseStats.toExercise() = Exercise(
    id = id,
    name = name,
    type = exerciseType(type),
    lastDone = lastDone?.let(Instant::fromEpochMilliseconds),
    setCount = setCount,
)

private fun WorkoutEntity.toWorkout() = Workout(
    id = id,
    startedAt = Instant.fromEpochMilliseconds(startedAt),
    endedAt = endedAt?.let(Instant::fromEpochMilliseconds),
)

private fun WorkoutSetEntity.toSet() = LoggedSet(
    id = id,
    workoutId = workoutId,
    exerciseId = exerciseId,
    amount = SetAmount(reps = reps ?: 0, weightGrams = weightGrams ?: 0, seconds = seconds ?: 0),
    doneAt = Instant.fromEpochMilliseconds(doneAt),
)
