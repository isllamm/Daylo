package app.daylo.feature.water.impl.reminders

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderButton
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderRule
import app.daylo.core.reminders.ReminderSchedule
import app.daylo.core.reminders.ReminderSource
import app.daylo.core.reminders.ReminderText
import app.daylo.core.ui.AppText
import app.daylo.feature.water.impl.domain.WaterAmounts
import app.daylo.feature.water.impl.domain.WaterRepository
import app.daylo.feature.water.impl.domain.rangeOf
import app.daylo.feature.water.impl.resources.Res
import app.daylo.feature.water.impl.resources.water_add_glass
import app.daylo.feature.water.impl.resources.water_channel
import app.daylo.feature.water.impl.resources.water_reminder_body
import app.daylo.feature.water.impl.resources.water_reminder_title
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Quiet water reminders every few hours, with a "+250 ml" button. */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<ReminderSource>())
class WaterReminderSource(
    private val repository: WaterRepository,
    private val clock: AppClock,
    private val text: AppText,
) : ReminderSource {
    override val owner: String = OWNER

    override val changes: Flow<Unit> = repository.settings.map { }

    override suspend fun rules(today: LocalDate): List<ReminderRule> {
        val settings = repository.settings.first()
        if (!settings.remindersOn) return emptyList()
        return listOf(
            ReminderRule(
                key = KEY,
                channel = ReminderChannel.Water,
                schedule = ReminderSchedule.Interval(settings.everyMinutes, settings.from, settings.until),
                text = ReminderText(text.get(Res.string.water_reminder_title), text.get(Res.string.water_reminder_body)),
                buttons = listOf(
                    ReminderButton(ReminderAction.Taken, text.get(Res.string.water_add_glass, text.number(WaterAmounts.GLASS.toLong()))),
                ),
            ),
        )
    }

    override suspend fun channelNames() = mapOf(ReminderChannel.Water to text.get(Res.string.water_channel))

    /** No reminder once today's goal is reached. Android asks this right before showing; iOS can't. */
    override suspend fun isDue(id: ReminderId): Boolean {
        val settings = repository.settings.first()
        if (!settings.remindersOn) return false
        val range = clock.rangeOf(clock.today())
        return repository.total(range.start, range.end) < settings.goalMl
    }

    override suspend fun onAction(id: ReminderId, action: ReminderAction) {
        if (action == ReminderAction.Taken) repository.add(WaterAmounts.GLASS, clock.now())
    }

    companion object {
        const val OWNER = "water"
        const val KEY = "$OWNER:goal"
    }
}
