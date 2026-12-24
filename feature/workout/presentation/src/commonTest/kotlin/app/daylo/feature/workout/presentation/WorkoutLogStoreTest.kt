package app.daylo.feature.workout.presentation

import app.cash.turbine.test
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.workout.domain.model.Exercise
import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.model.LoggedSet
import app.daylo.feature.workout.domain.model.SetAmount
import app.daylo.feature.workout.domain.model.Workout
import app.daylo.feature.workout.domain.model.WorkoutSummary
import app.daylo.feature.workout.domain.model.WorkoutTemplate
import app.daylo.feature.workout.domain.repository.WorkoutRepository
import app.daylo.feature.workout.domain.repository.WorkoutTemplateRepository
import app.daylo.feature.workout.domain.rules.WorkoutRules
import app.daylo.feature.workout.domain.usecase.DeleteSetUseCase
import app.daylo.feature.workout.domain.usecase.FinishWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.GetLastSetUseCase
import app.daylo.feature.workout.domain.usecase.GetOrCreateSuggestedExerciseUseCase
import app.daylo.feature.workout.domain.usecase.GetWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.IsPersonalRecordUseCase
import app.daylo.feature.workout.domain.usecase.LogSetUseCase
import app.daylo.feature.workout.domain.usecase.ObserveExerciseSetsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveExercisesUseCase
import app.daylo.feature.workout.domain.usecase.ObserveOpenWorkoutUseCase
import app.daylo.feature.workout.domain.usecase.ObserveRecentWorkoutsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveRestSecondsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveWorkoutSetsUseCase
import app.daylo.feature.workout.domain.usecase.ObserveWorkoutTemplatesUseCase
import app.daylo.feature.workout.domain.usecase.SetRestSecondsUseCase
import app.daylo.feature.workout.domain.usecase.StartRoutinePresetUseCase
import app.daylo.feature.workout.domain.usecase.StartWorkoutUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDateTime

class WorkoutLogStoreTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 18, 0))
    private val repository = InMemoryWorkouts()

    private suspend fun openLogger(scope: CoroutineScope): Pair<Long, WorkoutLogStore> {
        val workoutId = StartWorkoutUseCase(repository, clock)()
        val store = WorkoutLogStore(
            workoutId = workoutId,
            getWorkout = GetWorkoutUseCase(repository),
            observeExercises = ObserveExercisesUseCase(repository),
            observeWorkoutSets = ObserveWorkoutSetsUseCase(repository),
            getLastSet = GetLastSetUseCase(repository),
            getOrCreateSuggestedExercise = GetOrCreateSuggestedExerciseUseCase(repository),
            logSet = LogSetUseCase(repository, clock),
            isPersonalRecord = IsPersonalRecordUseCase(repository),
            deleteSetUseCase = DeleteSetUseCase(repository),
            finishWorkout = FinishWorkoutUseCase(repository, clock),
            observeRestSeconds = ObserveRestSecondsUseCase(repository),
            setRestSeconds = SetRestSecondsUseCase(repository),
            clock = clock,
        ).apply { attach(scope) }
        return workoutId to store
    }

    @Test
    fun repeatingASetTakesTwoTaps() = runStoreTest {
        val bench = repository.saveExercise(null, "Bench press", ExerciseType.Weight)
        val squat = repository.saveExercise(null, "Squat", ExerciseType.Weight)
        repository.addSet(0, bench, ExerciseType.Weight, SetAmount(reps = 8, weightGrams = 60_000), clock.instant - 7.days)
        repository.addSet(0, squat, ExerciseType.Weight, SetAmount(reps = 5, weightGrams = 80_000), clock.instant - 3.days)
        val (workoutId, store) = openLogger(backgroundScope)
        assertEquals(squat, store.state.value.selectedId)

        store.onIntent(WorkoutLogIntent.Choose(bench))
        assertTrue(store.state.value.isRepeat)
        store.onIntent(WorkoutLogIntent.Log)
        val logged = repository.sets.value.filter { it.workoutId == workoutId }
        assertEquals(listOf(SetAmount(reps = 8, weightGrams = 60_000)), logged.map { it.amount })

        store.onIntent(WorkoutLogIntent.Log)
        assertEquals(2, store.state.value.sets.size)
        assertEquals("Bench press", store.state.value.groups.single().exercise.name)
    }

    @Test
    fun changedNumbersLogANewSetThatRepeatsNext() = runStoreTest {
        val bench = repository.saveExercise(null, "Bench press", ExerciseType.Weight)
        repository.addSet(0, bench, ExerciseType.Weight, SetAmount(reps = 8, weightGrams = 60_000), clock.instant - 7.days)
        val (_, store) = openLogger(backgroundScope)

        store.onIntent(WorkoutLogIntent.WeightStep(up = true))
        assertEquals(62_500, store.state.value.amount.weightGrams)
        assertFalse(store.state.value.isRepeat)
        store.onIntent(WorkoutLogIntent.Log)
        assertTrue(store.state.value.isRepeat)

        store.onIntent(WorkoutLogIntent.Weight(null))
        assertFalse(store.state.value.canLog)
        store.onIntent(WorkoutLogIntent.Log)
        assertEquals(1, store.state.value.sets.size)
    }

    @Test
    fun aSetStartsTheRestTimer() = runStoreTest {
        repository.saveExercise(null, "Plank", ExerciseType.Time)
        val (_, store) = openLogger(backgroundScope)
        assertNull(store.state.value.selectedId)
        store.onIntent(WorkoutLogIntent.Choose(store.state.value.exercises.single().id))
        assertEquals(SetAmount(seconds = 30), store.state.value.amount)

        store.onIntent(WorkoutLogIntent.Log)
        assertEquals(clock.instant + WorkoutRules.DEFAULT_REST.seconds, store.state.value.restUntil)

        store.onIntent(WorkoutLogIntent.RestLonger)
        assertEquals(clock.instant + (WorkoutRules.DEFAULT_REST + 15).seconds, store.state.value.restUntil)
        assertEquals(WorkoutRules.DEFAULT_REST + 15, store.state.value.restSeconds)

        store.onIntent(WorkoutLogIntent.SkipRest)
        assertNull(store.state.value.restUntil)
    }

    @Test
    fun aSuggestedOrNewExerciseIsPickedAtOnce() = runStoreTest {
        val (_, store) = openLogger(backgroundScope)
        store.onIntent(WorkoutLogIntent.AddSuggested("Push-up", ExerciseType.Reps))
        assertEquals("Push-up", store.state.value.selected?.name)
        assertEquals(SetAmount(reps = 10), store.state.value.amount)

        repository.saveExercise(null, "Dips", ExerciseType.Reps)
        assertEquals("Dips", store.state.value.selected?.name)

        store.onIntent(WorkoutLogIntent.AddSuggested("push-up", ExerciseType.Reps))
        assertEquals("Push-up", store.state.value.selected?.name)
        assertEquals(2, store.state.value.exercises.size)
    }

    @Test
    fun deletingTheLastSetMeansRepeatCopiesTheOneBefore() = runStoreTest {
        val rows = repository.saveExercise(null, "Row", ExerciseType.Reps)
        val (_, store) = openLogger(backgroundScope)
        store.onIntent(WorkoutLogIntent.Choose(rows))
        store.onIntent(WorkoutLogIntent.Log)
        store.onIntent(WorkoutLogIntent.Reps(12))
        store.onIntent(WorkoutLogIntent.Log)
        val second = store.state.value.sets.last()

        store.onIntent(WorkoutLogIntent.DeleteSet(second.id))
        assertEquals(SetAmount(reps = 10), store.state.value.lastSet?.amount)
        assertEquals(1, store.state.value.sets.size)
    }

    @Test
    fun finishingAsksFirstThenSaves() = runStoreTest {
        val rows = repository.saveExercise(null, "Row", ExerciseType.Reps)
        val (workoutId, store) = openLogger(backgroundScope)
        store.onIntent(WorkoutLogIntent.Choose(rows))
        store.onIntent(WorkoutLogIntent.Log)

        store.onIntent(WorkoutLogIntent.Finish)
        assertTrue(store.state.value.confirmFinish)
        assertNull(repository.workout(workoutId)?.endedAt)
        store.effects.test {
            assertEquals<WorkoutLogEffect>(WorkoutLogEffect.SetLogged, awaitItem())
            store.onIntent(WorkoutLogIntent.ConfirmFinish)
            assertEquals<WorkoutLogEffect>(WorkoutLogEffect.Finished(kept = true), awaitItem())
        }
        assertEquals(clock.instant, repository.workout(workoutId)?.endedAt)
    }

    @Test
    fun theWorkoutPageShowsTheOpenWorkoutAndProgress() = runStoreTest {
        val bench = repository.saveExercise(null, "Bench press", ExerciseType.Weight)
        repository.addSet(0, bench, ExerciseType.Weight, SetAmount(reps = 5, weightGrams = 60_000), clock.instant - 14.days)
        repository.addSet(0, bench, ExerciseType.Weight, SetAmount(reps = 5, weightGrams = 65_000), clock.instant - 1.days)
        val page = WorkoutStore(
            observeExercises = ObserveExercisesUseCase(repository),
            observeRecentWorkouts = ObserveRecentWorkoutsUseCase(repository),
            observeOpenWorkout = ObserveOpenWorkoutUseCase(repository),
            observeWorkoutSets = ObserveWorkoutSetsUseCase(repository),
            observeExerciseSets = ObserveExerciseSetsUseCase(repository),
            observeTemplates = ObserveWorkoutTemplatesUseCase(
                object : WorkoutTemplateRepository {
                    override fun observeTemplates(): Flow<List<WorkoutTemplate>> = flowOf(emptyList())
                    override suspend fun saveTemplate(name: String, exerciseIds: List<Long>) = 1L
                    override suspend fun deleteTemplate(id: Long) = Unit
                },
            ),
            startWorkout = StartWorkoutUseCase(repository, clock),
            startRoutinePreset = StartRoutinePresetUseCase(repository, clock),
            clock = clock,
        ).apply { attach(backgroundScope) }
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

    private class InMemoryWorkouts : WorkoutRepository {
        private data class Row(val id: Long, val name: String, val type: ExerciseType)
        private val exercises = MutableStateFlow<List<Row>>(emptyList())
        val workouts = MutableStateFlow<List<Workout>>(emptyList())
        val sets = MutableStateFlow<List<LoggedSet>>(emptyList())
        private val rest = MutableStateFlow(WorkoutRules.DEFAULT_REST)
        private var nextId = 1L

        private fun stats(row: Row, sets: List<LoggedSet>): Exercise {
            val own = sets.filter { it.exerciseId == row.id }
            return Exercise(row.id, row.name, row.type, own.maxOfOrNull { it.doneAt }, own.size)
        }

        override fun observeExercises(): Flow<List<Exercise>> = combine(exercises, sets) { rows, sets ->
            rows.map { stats(it, sets) }.sortedWith(compareBy<Exercise>({ it.lastDone == null }, { -(it.lastDone?.toEpochMilliseconds() ?: 0) }, { it.name.lowercase() }))
        }
        override suspend fun exercise(id: Long): Exercise? = exercises.value.firstOrNull { it.id == id }?.let { stats(it, sets.value) }
        override suspend fun exerciseNamed(name: String): Exercise? =
            exercises.value.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }?.let { stats(it, sets.value) }
        override suspend fun saveExercise(id: Long?, name: String, type: ExerciseType): Long {
            if (id != null && exercises.value.any { it.id == id }) {
                exercises.value = exercises.value.map { if (it.id == id) Row(id, name, type) else it }
                return id
            }
            val newId = nextId++
            exercises.value = exercises.value + Row(newId, name, type)
            return newId
        }
        override suspend fun deleteExercise(id: Long) = Unit
        override fun observeOpen(): Flow<Workout?> = workouts.map { all -> all.lastOrNull { it.endedAt == null } }
        override suspend fun open(): Workout? = workouts.value.lastOrNull { it.endedAt == null }
        override suspend fun start(at: Instant): Long {
            val id = nextId++
            workouts.value = workouts.value + Workout(id, at, null)
            return id
        }
        override suspend fun finish(id: Long, at: Instant) {
            workouts.value = workouts.value.map { if (it.id == id) it.copy(endedAt = at) else it }
        }
        override suspend fun deleteWorkout(id: Long) {
            workouts.value = workouts.value.filterNot { it.id == id }
            sets.value = sets.value.filterNot { it.workoutId == id }
        }
        override fun observeWorkout(id: Long): Flow<Workout?> = workouts.map { all -> all.firstOrNull { it.id == id } }
        override suspend fun workout(id: Long): Workout? = workouts.value.firstOrNull { it.id == id }
        override fun observeRecent(limit: Int): Flow<List<WorkoutSummary>> = combine(workouts, sets, exercises) { workouts, sets, rows ->
            workouts.filter { it.endedAt != null }.sortedByDescending { it.startedAt }.take(limit).map { workout ->
                val own = sets.filter { it.workoutId == workout.id }
                val names = own.map { it.exerciseId }.distinct().mapNotNull { id -> rows.firstOrNull { it.id == id }?.name }
                WorkoutSummary(workout.id, workout.startedAt, workout.endedAt!!, names, own.size)
            }
        }
        override fun observeSets(workoutId: Long): Flow<List<LoggedSet>> = sets.map { all -> all.filter { it.workoutId == workoutId } }
        override fun observeSetsOf(exerciseId: Long, since: Instant): Flow<List<LoggedSet>> =
            sets.map { all -> all.filter { it.exerciseId == exerciseId && it.doneAt >= since } }
        override suspend fun lastSet(exerciseId: Long): LoggedSet? = sets.value.lastOrNull { it.exerciseId == exerciseId }
        override suspend fun lastSetIn(workoutId: Long): LoggedSet? = sets.value.lastOrNull { it.workoutId == workoutId }
        override suspend fun addSet(workoutId: Long, exerciseId: Long, type: ExerciseType, amount: SetAmount, at: Instant): Long {
            val id = nextId++
            sets.value = sets.value + LoggedSet(id, workoutId, exerciseId, amount, at)
            return id
        }
        override suspend fun deleteSet(id: Long) {
            sets.value = sets.value.filterNot { it.id == id }
        }
        override val restSeconds: Flow<Int> = rest
        override suspend fun setRestSeconds(seconds: Int) {
            rest.value = seconds
        }
    }
}
