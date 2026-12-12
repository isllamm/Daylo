package app.daylo.feature.settings.presentation.reminders

import app.daylo.core.common.AppClock
import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderRule
import app.daylo.core.reminders.ReminderSchedule
import app.daylo.core.reminders.ReminderSource
import app.daylo.core.reminders.ReminderText
import app.daylo.core.ui.AppText
import app.daylo.feature.settings.domain.rules.BackupReminderDates
import app.daylo.feature.settings.domain.usecase.ObserveBackupPreferencesUseCase
import app.daylo.feature.settings.presentation.resources.Res
import app.daylo.feature.settings.presentation.resources.backup_reminder_days
import app.daylo.feature.settings.presentation.resources.backup_reminder_never
import app.daylo.feature.settings.presentation.resources.backup_reminder_title
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime

/**
 * Everything lives on the phone, so a lost phone loses it all. This reminds you to save a backup file
 * every [BackupReminderDates.EVERY_DAYS] days after the last one; with no backup yet, on the 1st of each month. Turned off in Backup.
 */
class BackupReminderSource(
    private val observePreferences: ObserveBackupPreferencesUseCase,
    private val clock: AppClock,
    private val text: AppText,
) : ReminderSource {
    override val owner: String = OWNER

    override val changes: Flow<Unit> = observePreferences().map { }

    override suspend fun rules(today: LocalDate): List<ReminderRule> {
        val prefs = observePreferences().first()
        if (!prefs.monthlyReminder) return emptyList()
        val last = prefs.lastBackupAt?.toLocalDateTime(clock.timeZone())?.date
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
        val prefs = observePreferences().first()
        if (!prefs.monthlyReminder) return false
        val last = prefs.lastBackupAt?.toLocalDateTime(clock.timeZone())?.date ?: return true
        return last.daysUntil(id.occurrence.date) >= BackupReminderDates.EVERY_DAYS
    }

    override suspend fun onAction(id: ReminderId, action: ReminderAction) = Unit

    companion object {
        const val OWNER = "backup"
    }
}
