package app.daylo.feature.settings.domain.rules

import app.daylo.feature.settings.domain.model.PassphraseError
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/** When the backup reminder comes. Plain dates, so it is easy to test. */
object BackupReminderDates {
    const val EVERY_DAYS = 30
    val AT = LocalTime(10, 0)

    /**
     * The next reminder day on or after [today]: every 30 days after [lastBackup],
     * or the 1st of the month when there was never a backup.
     */
    fun next(lastBackup: LocalDate?, today: LocalDate): LocalDate {
        if (lastBackup == null) {
            return if (today.day == 1) today else LocalDate(today.year, today.month, 1).plus(1, DateTimeUnit.MONTH)
        }
        val first = lastBackup.plus(EVERY_DAYS, DateTimeUnit.DAY)
        if (first >= today) return first
        val periods = (lastBackup.daysUntil(today) + EVERY_DAYS - 1) / EVERY_DAYS
        return lastBackup.plus(periods * EVERY_DAYS, DateTimeUnit.DAY)
    }
}

object BackupRules {
    const val MIN_PASSPHRASE_LENGTH = 8

    fun validatePassphrase(passphrase: String, repeat: String): PassphraseError? = when {
        passphrase.length < MIN_PASSPHRASE_LENGTH -> PassphraseError.TooShort
        passphrase != repeat -> PassphraseError.NoMatch
        else -> null
    }

    /** "daylo-backup-2026-12-10"; the ".daylo" ending is added by the save screen. */
    fun fileName(date: LocalDate): String = "daylo-backup-$date"
}
