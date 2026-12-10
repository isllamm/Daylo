package app.daylo.feature.settings

import app.daylo.core.common.AppClock
import app.daylo.core.reminders.Attempt
import app.daylo.core.reminders.PlannedReminder
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderText
import app.daylo.core.ui.AppText
import app.daylo.feature.settings.resources.Res
import app.daylo.feature.settings.resources.settings_test_reminder_body
import app.daylo.feature.settings.resources.settings_test_reminder_title
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.datetime.toLocalDateTime

/** Shows one notification now, so the user can see that reminders reach them. */
fun interface TestReminder {
    suspend fun send()
}

@Inject
@ContributesBinding(AppScope::class)
class EngineTestReminder(
    private val engine: ReminderEngine,
    private val clock: AppClock,
    private val text: AppText,
) : TestReminder {
    override suspend fun send() {
        val now = clock.now()
        val local = now.toLocalDateTime(clock.timeZone())
        engine.showNow(
            PlannedReminder(
                id = ReminderId("system:test", local, Attempt.First),
                channel = ReminderChannel.General,
                at = now,
                local = local,
                text = ReminderText(text.get(Res.string.settings_test_reminder_title), text.get(Res.string.settings_test_reminder_body)),
            ),
        )
    }
}
