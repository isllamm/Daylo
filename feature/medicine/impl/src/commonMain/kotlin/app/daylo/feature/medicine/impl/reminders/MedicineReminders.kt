package app.daylo.feature.medicine.impl.reminders

import app.daylo.core.common.AppClock
import app.daylo.core.reminders.Attempt
import app.daylo.core.reminders.FollowUp
import app.daylo.core.reminders.PlannedReminder
import app.daylo.core.reminders.ReminderAction
import app.daylo.core.reminders.ReminderButton
import app.daylo.core.reminders.ReminderChannel
import app.daylo.core.reminders.ReminderEngine
import app.daylo.core.reminders.ReminderId
import app.daylo.core.reminders.ReminderRule
import app.daylo.core.reminders.ReminderSchedule
import app.daylo.core.reminders.ReminderScheduler
import app.daylo.core.reminders.ReminderSource
import app.daylo.core.reminders.ReminderText
import app.daylo.core.ui.AppText
import app.daylo.feature.medicine.impl.domain.AnswerDose
import app.daylo.feature.medicine.impl.domain.DoseAnswer
import app.daylo.feature.medicine.impl.domain.Medicine
import app.daylo.feature.medicine.impl.domain.MedicineRepository
import app.daylo.feature.medicine.impl.domain.RefillAlert
import app.daylo.feature.medicine.impl.resources.Res
import app.daylo.feature.medicine.impl.resources.medicine_channel
import app.daylo.feature.medicine.impl.resources.medicine_follow_up_title
import app.daylo.feature.medicine.impl.resources.medicine_mark_taken
import app.daylo.feature.medicine.impl.resources.medicine_refill_body
import app.daylo.feature.medicine.impl.resources.medicine_refill_title
import app.daylo.feature.medicine.impl.resources.medicine_reminder_body_empty
import app.daylo.feature.medicine.impl.resources.medicine_reminder_title
import app.daylo.feature.medicine.impl.resources.medicine_skip
import app.daylo.feature.medicine.impl.resources.medicine_snooze
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

/** Medicine reminders: one at each dose time, one more [FOLLOW_UP_MINUTES] later if nothing was done. */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<ReminderSource>())
class MedicineReminderSource(
    private val repository: MedicineRepository,
    private val answerDose: AnswerDose,
    private val text: AppText,
) : ReminderSource {
    override val owner: String = OWNER

    override val changes: Flow<Unit> = merge(
        repository.observeMedicines().map { },
        repository.observeRecordChanges(),
    )

    override suspend fun rules(today: LocalDate): List<ReminderRule> {
        val medicines = repository.medicines().filter { it.times.isNotEmpty() && it.days.isNotEmpty() }
        if (medicines.isEmpty()) return emptyList()
        val done = repository.records(from = today.minus(2, DateTimeUnit.DAY)).groupBy { it.medicineId }
        val buttons = listOf(
            ReminderButton(ReminderAction.Taken, text.get(Res.string.medicine_mark_taken)),
            ReminderButton(ReminderAction.Snooze, text.get(Res.string.medicine_snooze, text.number(ReminderEngine.SNOOZE_MINUTES.toLong()))),
            ReminderButton(ReminderAction.Skip, text.get(Res.string.medicine_skip)),
        )
        val emptyBody = text.get(Res.string.medicine_reminder_body_empty)
        return medicines.map { medicine ->
            val body = medicine.dose.ifBlank { emptyBody }
            ReminderRule(
                key = keyOf(medicine.id),
                channel = ReminderChannel.Medicine,
                schedule = ReminderSchedule.Daily(medicine.times, medicine.days, medicine.startDate, medicine.endDate),
                text = ReminderText(text.get(Res.string.medicine_reminder_title, medicine.name), body),
                buttons = buttons,
                followUp = FollowUp(FOLLOW_UP_MINUTES.minutes, ReminderText(text.get(Res.string.medicine_follow_up_title, medicine.name), body)),
                done = done[medicine.id].orEmpty().map { LocalDateTime(it.date, it.time) }.toSet(),
            )
        }
    }

    override suspend fun channelNames(): Map<ReminderChannel, String> =
        mapOf(ReminderChannel.Medicine to text.get(Res.string.medicine_channel))

    override suspend fun isDue(id: ReminderId): Boolean {
        val medicineId = medicineIdOf(id) ?: return false
        repository.medicine(medicineId) ?: return false
        return repository.record(medicineId, id.occurrence.date, id.occurrence.time) == null
    }

    override suspend fun onAction(id: ReminderId, action: ReminderAction) {
        val medicineId = medicineIdOf(id) ?: return
        val answer = when (action) {
            ReminderAction.Taken -> DoseAnswer.Taken
            ReminderAction.Skip -> DoseAnswer.Skipped
            ReminderAction.Snooze -> return
        }
        answerDose(medicineId, id.occurrence.date, id.occurrence.time, answer)
    }

    companion object {
        const val OWNER = "medicine"
        const val FOLLOW_UP_MINUTES = 15

        fun keyOf(medicineId: Long) = "$OWNER:$medicineId"

        fun medicineIdOf(id: ReminderId): Long? = id.ruleKey.substringAfter(':').toLongOrNull()
    }
}

/** "Refill Vitamin D soon · 9 left", shown once, when the stock reaches the refill level. */
@Inject
@ContributesBinding(AppScope::class)
class NotificationRefillAlert(
    private val scheduler: ReminderScheduler,
    private val text: AppText,
    private val clock: AppClock,
) : RefillAlert {
    override suspend fun send(medicine: Medicine) {
        val now = clock.now()
        val local = now.toLocalDateTime(clock.timeZone())
        val reminder = PlannedReminder(
            id = ReminderId("medicine-refill:${medicine.id}", local, Attempt.First),
            channel = ReminderChannel.Medicine,
            at = now,
            local = local,
            text = ReminderText(
                title = text.get(Res.string.medicine_refill_title, medicine.name),
                body = text.get(Res.string.medicine_refill_body, text.number((medicine.stock ?: 0).toLong())),
            ),
        )
        scheduler.showNow(reminder, text.get(Res.string.medicine_channel))
    }
}
