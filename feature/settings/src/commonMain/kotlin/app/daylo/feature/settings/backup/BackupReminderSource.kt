package app.daylo.feature.settings.backup

import app.daylo.core.backup.BackupSettings
import app.daylo.core.common.AppClock
import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderRule
import app.daylo.core.reminders.ReminderSchedule
import app.daylo.core.reminders.ReminderSource
import app.daylo.core.reminders.ReminderText
import app.daylo.core.ui.AppText
import app.daylo.feature.settings.resources.Res
import app.daylo.feature.settings.resources.backup_reminder_days
import app.daylo.feature.settings.resources.backup_reminder_never
import app.daylo.feature.settings.resources.backup_reminder_title
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * Everything lives on the phone, so a lost phone loses it all. This reminds you to save a backup file
 * every [EVERY_DAYS] days after the last one; with no backup yet, on the 1st of each month. Turned off in Backup.
 */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<ReminderSource>())
class BackupReminderSource(
    private val settings: BackupSettings,
    private val clock: AppClock,
    private val text: AppText,
) : ReminderSource {
    override val owner: String = OWNER

    override val changes: Flow<Unit> = combine(settings.lastBackupAt, settings.monthlyReminder) { _, _ -> }

    override suspend fun rules(today: LocalDate): List<ReminderRule> {
        if (!settings.monthlyReminder.first()) return emptyList()
        val last = lastBackupDate()
        val date = BackupReminderDates.next(last, today)
        val body = if (last == null) {
            text.get(Res.string.backup_reminder_never)
        } else {
            val days = last.daysUntil(date)
            text.plural(Res.plurals.backup_reminder_days, days, text.number(days.toLong()))
        }
        return listOf(
            ReminderRule(
                key = "$OWNER:monthly",
                channel = ReminderChannel.General,
                schedule = ReminderSchedule.Daily(
                    times = listOf(BackupReminderDates.AT),
                    days = DayOfWeek.entries.toSet(),
                    startDate = date,
                    endDate = date,
                ),
                text = ReminderText(text.get(Res.string.backup_reminder_title), body),
            ),
        )
    }

    // The General channel is named by Daylo itself.
    override suspend fun channelNames(): Map<ReminderChannel, String> = emptyMap()

    /** Not needed any more once a backup was made after the reminder was planned. */
    override suspend fun isDue(id: ReminderId): Boolean {
        if (!settings.monthlyReminder.first()) return false
        val last = lastBackupDate() ?: return true
        return last.daysUntil(id.occurrence.date) >= BackupReminderDates.EVERY_DAYS
    }

    override suspend fun onAction(id: ReminderId, action: ReminderAction) = Unit

    private suspend fun lastBackupDate(): LocalDate? =
        settings.lastBackupAt.first()?.toLocalDateTime(clock.timeZone())?.date

    companion object {
        const val OWNER = "backup"
    }
}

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
