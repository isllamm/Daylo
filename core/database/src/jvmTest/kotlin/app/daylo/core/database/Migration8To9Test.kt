package app.daylo.core.database

import androidx.room3.Room
import app.daylo.core.database.expense.CapturedTransactionEntity
import app.daylo.core.database.rituals.DailyTaskEntity
import app.daylo.core.database.rituals.FocusSessionEntity
import app.daylo.core.database.rituals.HabitEntity
import app.daylo.core.database.rituals.HabitLogEntity
import app.daylo.core.database.workout.WorkoutTemplateEntity
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/** A phone with the version 8 database keeps its prayer logs and gains the Daylo 2.0 tables. */
class Migration8To9Test {
    @Test
    fun version8UpgradesToVersion9WithoutLosingData() = runTest {
        val file = File.createTempFile("daylo-migration-8-9", ".db").apply { delete(); deleteOnExit() }
        createDatabaseFromSchema(
            file,
            version = 8,
            fill = listOf(
                "INSERT INTO prayer_log (date, prayer, prayedAt) VALUES (20435, 'Fajr', 123456)",
            ),
        )

        val database = Room.databaseBuilder<AppDatabase>(name = file.absolutePath).buildDayloDatabase(Dispatchers.IO)
        try {
            assertEquals("Fajr", database.prayerLogDao().forDate(20_435).single().prayer)

            database.capturedTransactionDao().insertIgnore(
                CapturedTransactionEntity(
                    dedupeKey = "cib:1",
                    provider = "CIB",
                    merchant = "Starbucks",
                    amountPiasters = 11_500,
                    suggestedCategoryKey = "food",
                    date = 20_435,
                    capturedAt = 100L,
                ),
            )
            assertEquals(1, database.capturedTransactionDao().observePending().first().size)

            val taskId = database.ritualsDao().insertTask(
                DailyTaskEntity(title = "Ship deck", date = 20_435, anchorPrayer = "Dhuhr", createdAt = 100L),
            )
            assertEquals(taskId, database.ritualsDao().tasksForDate(20_435).single().id)

            val habitId = database.ritualsDao().insertHabit(HabitEntity(name = "Adhkar", createdAt = 100L))
            database.ritualsDao().insertHabitLog(HabitLogEntity(habitId = habitId, date = 20_435, loggedAt = 100L))
            assertEquals(1, database.ritualsDao().observeHabitLogsBetween(20_435, 20_435).first().size)

            database.ritualsDao().insertFocusSession(
                FocusSessionEntity(label = "Deep work", durationMinutes = 25, date = 20_435, completedAt = 100L),
            )
            assertEquals(25, database.ritualsDao().observeFocusMinutesBetween(20_435, 20_435).first())

            database.workoutTemplateDao().insert(
                WorkoutTemplateEntity(name = "Push Day", exerciseIdsCsv = "1,2", createdAt = 100L),
            )
            assertEquals("Push Day", database.workoutTemplateDao().observeAll().first().single().name)
        } finally {
            database.close()
            file.delete()
        }
    }
}
