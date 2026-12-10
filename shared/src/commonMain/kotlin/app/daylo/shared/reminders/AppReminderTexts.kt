package app.daylo.shared.reminders

import app.daylo.core.reminders.ReminderSystemTexts
import app.daylo.core.reminders.ReminderText
import app.daylo.core.ui.AppText
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.reminders_channel_general
import app.daylo.shared.resources.reminders_keep_alive_body
import app.daylo.shared.resources.reminders_keep_alive_title
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject

/** Daylo's own notification texts, in the app's language. */
@Inject
@ContributesBinding(AppScope::class)
class AppReminderTexts(private val text: AppText) : ReminderSystemTexts {
    override suspend fun generalChannelName(): String = text.get(Res.string.reminders_channel_general)

    override suspend fun keepAlive(): ReminderText = ReminderText(
        title = text.get(Res.string.reminders_keep_alive_title),
        body = text.get(Res.string.reminders_keep_alive_body),
    )
}
