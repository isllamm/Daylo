package app.daylo.core.database

import androidx.room3.Room
import app.daylo.core.database.workout.ExerciseEntity
import app.daylo.core.database.workout.WorkoutEntity
import app.daylo.core.database.workout.WorkoutSetEntity
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/** A phone with the phase 4 database (version 4) must keep its data when the app updates to version 5. */
class Migration4To5Test {
    @Test
    fun version4UpgradesToVersion5WithoutLosingData() = runTest {
        val file = File.createTempFile("daylo-migration", ".db").apply { delete(); deleteOnExit() }
        createDatabaseFromSchema(
            file,
            version = 4,
            fill = listOf(
                "INSERT INTO expense (amountPiasters, categoryId, note, date, billId, createdAt) VALUES (3550, NULL, 'coffee', 20430, NULL, 1)",
                "INSERT INTO note (kind, title, body, url, pinned, createdAt, updatedAt, searchText) " +
                    "VALUES ('link', 'Room', '', 'https://developer.android.com', 0, 1, 1, 'room developer android com')",
            ),
        )

        val database = Room.databaseBuilder<AppDatabase>(name = file.absolutePath).buildDayloDatabase(Dispatchers.IO)
        try {
            assertEquals(listOf("coffee"), database.backupDao().expenses().map { it.note })
            // The search index made by version 4 still finds the note.
            assertEquals(listOf("Room"), database.noteDao().observe("andr*", null).first().map { it.title })

            // The new workout tables work.
            val workouts = database.workoutDao()
            val bench = workouts.insertExercise(ExerciseEntity(name = "Bench press", type = "weight", createdAt = 1, updatedAt = 1))
            val workout = workouts.insertWorkout(WorkoutEntity(startedAt = 1_000, endedAt = null))
            workouts.insertSet(WorkoutSetEntity(workoutId = workout, exerciseId = bench, reps = 10, weightGrams = 60_000, seconds = null, doneAt = 2_000))
            assertEquals(workout, workouts.open()?.id)
            assertEquals(60_000, workouts.lastSetOf(bench)?.weightGrams)

            // Deleting an exercise takes its sets; a finished workout left empty goes too.
            workouts.finish(workout, 3_000)
            workouts.deleteExercise(bench)
            workouts.deleteEmptyFinishedWorkouts()
            assertNull(workouts.workout(workout))
        } finally {
            database.close()
            file.delete()
        }
    }
}
