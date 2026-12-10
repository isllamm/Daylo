package app.daylo.feature.bills.impl.reminders

import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderButton
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderRule
import app.daylo.core.reminders.ReminderSchedule
import app.daylo.core.reminders.ReminderSource
import app.daylo.core.reminders.ReminderText
import app.daylo.core.ui.AppText
import app.daylo.feature.bills.impl.domain.BillDates
import app.daylo.feature.bills.impl.domain.BillRepository
import app.daylo.feature.bills.impl.domain.MarkBillPaid
import app.daylo.feature.bills.impl.resources.Res
import app.daylo.feature.bills.impl.resources.bills_channel
import app.daylo.feature.bills.impl.resources.bills_due_in_days
import app.daylo.feature.bills.impl.resources.bills_due_today
import app.daylo.feature.bills.impl.resources.bills_due_tomorrow
import app.daylo.feature.bills.impl.resources.bills_mark_paid
import app.daylo.feature.bills.impl.resources.bills_reminder_title
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** One reminder per unpaid bill, the chosen number of days before it is due. "Mark paid" works from the notification. */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<ReminderSource>())
class BillReminderSource(
    private val repository: BillRepository,
    private val markBillPaid: MarkBillPaid,
    private val text: AppText,
) : ReminderSource {
    override val owner: String = OWNER

    override val changes: Flow<Unit> = repository.observeAll().map { }

    override suspend fun rules(today: LocalDate): List<ReminderRule> {
        val bills = repository.active().filter { it.remindOn >= today }
        if (bills.isEmpty()) return emptyList()
        val buttons = listOf(ReminderButton(ReminderAction.Taken, text.get(Res.string.bills_mark_paid)))
        return bills.map { bill ->
            val due = when (val days = BillDates.daysLeft(bill.remindOn, bill.nextDue)) {
                0 -> text.get(Res.string.bills_due_today)
                1 -> text.get(Res.string.bills_due_tomorrow)
                else -> text.plural(Res.plurals.bills_due_in_days, days, text.number(days.toLong()))
            }
            ReminderRule(
                key = keyOf(bill.id),
                channel = ReminderChannel.Bills,
                schedule = ReminderSchedule.Daily(
                    times = listOf(bill.remindAt),
                    days = DayOfWeek.entries.toSet(),
                    startDate = bill.remindOn,
                    endDate = bill.remindOn,
                ),
                text = ReminderText(text.get(Res.string.bills_reminder_title, bill.name), "${text.money(bill.amount)} · $due"),
                buttons = buttons,
            )
        }
    }

    override suspend fun channelNames(): Map<ReminderChannel, String> =
        mapOf(ReminderChannel.Bills to text.get(Res.string.bills_channel))

    /** Still unpaid: the bill's next reminder day is the one this notification was planned for. */
    override suspend fun isDue(id: ReminderId): Boolean {
        val bill = billIdOf(id)?.let { repository.bill(it) } ?: return false
        return bill.active && bill.remindOn == id.occurrence.date
    }

    override suspend fun onAction(id: ReminderId, action: ReminderAction) {
        if (action != ReminderAction.Taken || !isDue(id)) return
        billIdOf(id)?.let { markBillPaid(it) }
    }

    companion object {
        const val OWNER = "bill"

        fun keyOf(billId: Long) = "$OWNER:$billId"

        fun billIdOf(id: ReminderId): Long? = id.ruleKey.substringAfter(':').toLongOrNull()
    }
}
