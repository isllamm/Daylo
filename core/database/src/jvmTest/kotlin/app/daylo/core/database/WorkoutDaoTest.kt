package app.daylo.core.database

import androidx.room3.Room
import app.daylo.core.database.workout.ExerciseEntity
import app.daylo.core.database.workout.WorkoutEntity
import app.daylo.core.database.workout.WorkoutSetEntity
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class WorkoutDaoTest {
    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>().buildDayloDatabase(Dispatchers.IO)
    private val dao = database.workoutDao()

    @AfterTest
    fun close() = database.close()

    private suspend fun exercise(name: String, type: String = "weight") =
        dao.insertExercise(ExerciseEntity(name = name, type = type, createdAt = 1, updatedAt = 1))

    private suspend fun set(workout: Long, exercise: Long, at: Long, reps: Int = 5, grams: Int? = 60_000) =
        dao.insertSet(WorkoutSetEntity(workoutId = workout, exerciseId = exercise, reps = reps, weightGrams = grams, seconds = null, doneAt = at))

    @Test
    fun exercisesComeMostRecentFirstWithTheirCounts() = runTest {
        val squat = exercise("Squat")
        val bench = exercise("bench press")
        val plank = exercise("Plank", "time")
        val curl = exercise("Curl")
        val workout = dao.insertWorkout(WorkoutEntity(startedAt = 0, endedAt = 100))
        set(workout, squat, at = 10)
        set(workout, bench, at = 20)
        set(workout, bench, at = 30)

        val list = dao.observeExercises().first()
        // Done ones by last set, newest first; never done ones by name, ignoring case.
        assertEquals(listOf("bench press", "Squat", "Curl", "Plank"), list.map { it.name })
        assertEquals(listOf(2, 1, 0, 0), list.map { it.setCount })
        assertEquals(30L, list.first().lastDone)
        assertNull(list.last().lastDone)
        assertEquals(bench, dao.exerciseNamed("BENCH PRESS")?.id)
        assertEquals(0, dao.exercise(plank)?.setCount)
        assertNull(dao.exercise(999))
        assertEquals(curl, dao.exercise(curl)?.id)
    }

    @Test
    fun historyListsFinishedWorkoutsWithTheirExercisesInOrder() = runTest {
        val squat = exercise("Squat")
        val bench = exercise("Bench")
        val old = dao.insertWorkout(WorkoutEntity(startedAt = 1_000, endedAt = 2_000))
        set(old, bench, at = 1_100)
        set(old, squat, at = 1_200)
        set(old, bench, at = 1_300)
        val newer = dao.insertWorkout(WorkoutEntity(startedAt = 5_000, endedAt = 6_000))
        set(newer, squat, at = 5_100)
        val open = dao.insertWorkout(WorkoutEntity(startedAt = 9_000, endedAt = null))
        set(open, squat, at = 9_100)

        val recent = dao.observeRecent(limit = 10).first()
        assertEquals(listOf(newer, old), recent.map { it.id }, "the open one is not history yet")
        assertEquals(listOf(1, 3), recent.map { it.setCount })
        val names = dao.observeRecentNames(limit = 10).first().groupBy({ it.workoutId }, { it.name })
        assertEquals(listOf("Bench", "Squat"), names[old])
        assertEquals(listOf("Squat"), names[newer])
        assertEquals(null, names[open])
        assertEquals(open, dao.open()?.id)

        // Only the newest one when the limit is one.
        assertEquals(listOf(newer), dao.observeRecent(limit = 1).first().map { it.id })
        assertEquals(setOf(newer), dao.observeRecentNames(limit = 1).first().map { it.workoutId }.toSet())

        // Sets since a time, oldest first, and the last set of an exercise or a workout.
        assertEquals(listOf(5_100L, 9_100L), dao.observeSetsOf(squat, since = 5_000).first().map { it.doneAt })
        assertEquals(9_100L, dao.lastSetOf(squat)?.doneAt)
        assertEquals(1_300L, dao.lastSetIn(old)?.doneAt)
    }
}
