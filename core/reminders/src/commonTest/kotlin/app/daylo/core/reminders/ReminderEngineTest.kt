package app.daylo.core.reminders

import app.daylo.core.database.reminder.ReminderSnoozeDao
import app.daylo.core.database.reminder.ReminderSnoozeEntity
import app.daylo.core.testing.FakeReminderScheduler
import app.daylo.core.testing.FakeSettingsRepository
import app.daylo.core.testing.TestAppClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class ReminderEngineTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 7, 0))
    private val scheduler = FakeReminderScheduler()
    private val snoozes = FakeSnoozeDao()
    private val source = FakeSource()
    private val engine = ReminderEngine(setOf(source), scheduler, snoozes, clock, FakeSystemTexts(), FakeSettingsRepository())
    private val dose = LocalDateTime(2026, 12, 10, 8, 0)

    @Test
    fun refreshSchedulesWhatThePlannerSays() = runTest {
        engine.refresh()
        assertTrue(scheduler.scheduled.any { it.id.occurrence == dose && it.id.attempt == Attempt.First })
        assertEquals("Medicine", scheduler.channelNames[ReminderChannel.Medicine])
        assertEquals("Daylo", scheduler.channelNames[ReminderChannel.General])
    }

    @Test
    fun snoozePutsTheReminderTenMinutesLater() = runTest {
        clock.instant = TestAppClock(LocalDateTime(2026, 12, 10, 8, 1)).instant
        val id = ReminderId("medicine:1", dose, Attempt.First)
        engine.onAction(id, ReminderAction.Snooze)

        assertEquals(listOf(id), scheduler.dismissed)
        val thisDose = scheduler.scheduled.filter { it.id.occurrence == dose }
        assertEquals(listOf(Attempt.Snoozed), thisDose.map { it.id.attempt })
        assertEquals(LocalDateTime(2026, 12, 10, 8, 11), thisDose.single().local)
    }

    @Test
    fun takenGoesToTheSourceAndClearsTheSnooze() = runTest {
        val id = ReminderId("medicine:1", dose, Attempt.Snoozed)
        snoozes.put(ReminderSnoozeEntity(id.occurrenceKey, id.ruleKey, dose.toString(), 0))
        engine.onAction(id, ReminderAction.Taken)

        assertEquals(listOf(id to ReminderAction.Taken), source.actions)
        assertTrue(snoozes.all().isEmpty())
        assertTrue(scheduler.scheduled.none { it.id.occurrence == dose })
    }

    @Test
    fun stopActionDismissesWithoutCallingSourceAndClearsSnooze() = runTest {
        val id = ReminderId("medicine:1", dose, Attempt.First)
        snoozes.put(ReminderSnoozeEntity(id.occurrenceKey, id.ruleKey, dose.toString(), 99))
        engine.onAction(id, ReminderAction.Stop)

        assertTrue(source.actions.isEmpty())
        assertTrue(snoozes.all().isEmpty())
        assertEquals(listOf(id), scheduler.dismissed)
    }

    @Test
    fun aDoneDoseIsNotShown() = runTest {
        val id = ReminderId("medicine:1", dose, Attempt.FollowUp)
        assertTrue(engine.shouldShow(id))
        source.done += dose
        assertFalse(engine.shouldShow(id))
    }

    private class FakeSource : ReminderSource {
        val done = mutableSetOf<LocalDateTime>()
        val actions = mutableListOf<Pair<ReminderId, ReminderAction>>()
        override val owner = "medicine"
        override val changes: Flow<Unit> = emptyFlow()

        override suspend fun rules(today: LocalDate) = listOf(
            ReminderRule(
                key = "medicine:1",
                channel = ReminderChannel.Medicine,
                schedule = ReminderSchedule.Daily(listOf(LocalTime(8, 0)), DayOfWeek.entries.toSet(), LocalDate(2026, 1, 1)),
                text = ReminderText("Time for Vitamin D", ""),
                done = done.toSet(),
            ),
        )

        override suspend fun channelNames() = mapOf(ReminderChannel.Medicine to "Medicine")
        override suspend fun isDue(id: ReminderId) = id.occurrence !in done
        override suspend fun onAction(id: ReminderId, action: ReminderAction) {
            actions += id to action
            done += id.occurrence
        }
    }

    private class FakeSystemTexts : ReminderSystemTexts {
        override suspend fun generalChannelName() = "Daylo"
        override suspend fun keepAlive() = ReminderText("Open Daylo", "")
    }

    private class FakeSnoozeDao : ReminderSnoozeDao {
        private val rows = mutableMapOf<String, ReminderSnoozeEntity>()
        override suspend fun all() = rows.values.toList()
        override suspend fun put(snooze: ReminderSnoozeEntity) {
            rows[snooze.occurrenceKey] = snooze
        }
        override suspend fun delete(occurrenceKey: String) {
            rows.remove(occurrenceKey)
        }
        override suspend fun deleteEndedBefore(beforeMillis: Long) {
            rows.values.removeAll { it.until < beforeMillis }
        }
    }
}
