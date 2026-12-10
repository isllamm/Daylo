package app.daylo.core.reminders

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.LocalDateTime

class ReminderIdTest {
    private val id = ReminderId("medicine:12", LocalDateTime(2026, 12, 10, 8, 0), Attempt.FollowUp)

    @Test
    fun survivesTheTripThroughText() {
        assertEquals(id, ReminderId.decode(id.encode()))
    }

    @Test
    fun everyAttemptSharesTheOccurrenceKey() {
        assertEquals(setOf(id.occurrenceKey), id.allAttempts().map { it.occurrenceKey }.toSet())
        assertEquals(Attempt.entries.size, id.allAttempts().size)
    }

    @Test
    fun badTextGivesNull() {
        assertNull(ReminderId.decode(null))
        assertNull(ReminderId.decode("medicine:12"))
        assertNull(ReminderId.decode("medicine:12|not-a-date|1"))
        assertNull(ReminderId.decode("medicine:12|2026-12-10T08:00|x"))
    }
}
