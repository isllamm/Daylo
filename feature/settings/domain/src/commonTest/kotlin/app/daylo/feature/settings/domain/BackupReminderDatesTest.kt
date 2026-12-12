package app.daylo.feature.settings.domain

import app.daylo.feature.settings.domain.rules.BackupReminderDates
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class BackupReminderDatesTest {
    @Test
    fun withNoBackupItComesOnTheFirstOfTheMonth() {
        assertEquals(LocalDate(2027, 1, 1), BackupReminderDates.next(null, LocalDate(2026, 12, 10)))
        assertEquals(LocalDate(2026, 12, 1), BackupReminderDates.next(null, LocalDate(2026, 12, 1)))
    }

    @Test
    fun itComesThirtyDaysAfterTheLastBackup() {
        assertEquals(LocalDate(2027, 1, 9), BackupReminderDates.next(LocalDate(2026, 12, 10), LocalDate(2026, 12, 11)))
        assertEquals(LocalDate(2027, 1, 9), BackupReminderDates.next(LocalDate(2026, 12, 10), LocalDate(2027, 1, 9)))
    }

    @Test
    fun afterAMissedDayItWaitsAnotherThirtyDaysInsteadOfNagging() {
        assertEquals(LocalDate(2027, 2, 8), BackupReminderDates.next(LocalDate(2026, 12, 10), LocalDate(2027, 1, 10)))
        assertEquals(LocalDate(2027, 2, 8), BackupReminderDates.next(LocalDate(2026, 12, 10), LocalDate(2027, 2, 8)))
    }
}
