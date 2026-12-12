package app.daylo.feature.settings.presentation.reminders

import app.daylo.core.common.AppClock
import app.daylo.core.reminders.Attempt
import app.daylo.core.reminders.PlannedReminder
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderText
import app.daylo.core.ui.AppText
import app.daylo.feature.settings.domain.repository.TestReminderGateway
import app.daylo.feature.settings.presentation.resources.Res
import app.daylo.feature.settings.presentation.resources.settings_test_reminder_body
import app.daylo.feature.settings.presentation.resources.settings_test_reminder_title
import kotlinx.datetime.toLocalDateTime

class EngineTestReminder(
    private val engine: ReminderEngine,
    private val clock: AppClock,
    private val text: AppText,
) : TestReminderGateway {
    override suspend fun send() {
        val now = clock.now()
        val local = now.toLocalDateTime(clock.timeZone())
        engine.showNow(
            PlannedReminder(
                id = ReminderId("system:test", local, Attempt.First),
                channel = ReminderChannel.General,
                at = now,
                local = local,
                text = ReminderText(
                    text.get(Res.string.settings_test_reminder_title),
                    text.get(Res.string.settings_test_reminder_body),
                ),
            ),
        )
    }
}
