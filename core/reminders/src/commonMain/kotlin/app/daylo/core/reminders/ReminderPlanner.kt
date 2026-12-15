package app.daylo.core.reminders

import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * Decides when every reminder fires. A pure function: same input, same output, so it is fully unit tested.
 * The platform schedulers only show what comes out of here.
 */
object ReminderPlanner {
    /** On iOS, medicine always gets at least this many days of reminders before water may use slots. */
    const val MEDICINE_FIRST_DAYS = 3

    const val KEEP_ALIVE_KEY = "system:keep-alive"

    fun plan(
        rules: List<ReminderRule>,
        snoozes: List<Snooze>,
        now: Instant,
        zone: TimeZone,
        capacity: ReminderCapacity,
        keepAlive: ReminderText?,
    ): List<PlannedReminder> {
        val end = now + capacity.horizon
        val snoozed = snoozes.associateBy { it.ruleKey to it.occurrence }

        val repeating = mutableListOf<PlannedReminder>()
        val oneOffs = mutableListOf<PlannedReminder>()
        for (rule in rules) {
            val schedule = rule.schedule
            if (schedule is ReminderSchedule.Interval && capacity.repeatingTriggers) {
                repeating += dailyRepeating(rule, schedule, now, zone)
            } else {
                oneOffs += oneOffs(rule, snoozed, now, end, zone)
            }
        }
        oneOffs.sortWith(compareBy<PlannedReminder>({ it.at }, { it.channel.ordinal }, { it.id.encode() }))

        val max = capacity.maxPending ?: return repeating + oneOffs

        // iOS: keep the last slot for the "open Daylo" notice.
        val slots = if (keepAlive != null) max - 1 else max
        val medicineFirst = now + MEDICINE_FIRST_DAYS.days
        val guaranteed = oneOffs.count {
            (it.channel == ReminderChannel.Medicine ||
                it.channel == ReminderChannel.MedicineAlert ||
                it.channel == ReminderChannel.PrayerAlert) &&
                it.at < medicineFirst
        }
        val keptRepeating = if (repeating.size + guaranteed <= slots) repeating else emptyList()
        val keptOneOffs = oneOffs.take((slots - keptRepeating.size).coerceAtLeast(0))

        val result = keptRepeating + keptOneOffs
        val runsOut = keptOneOffs.size < oneOffs.size || rules.any { it.continuesAfter(end, zone, capacity) }
        if (keepAlive == null || keptOneOffs.isEmpty() || !runsOut) return result

        val noticeAt = keptOneOffs.last().at + 1.minutes
        val noticeLocal = noticeAt.toLocalDateTime(zone)
        return result + PlannedReminder(
            id = ReminderId(KEEP_ALIVE_KEY, noticeLocal, Attempt.First),
            channel = ReminderChannel.General,
            at = noticeAt,
            local = noticeLocal,
            text = keepAlive,
        )
    }

    /** All one-off reminders of [rule] between now and [end]: first reminders, follow-ups and snoozed ones. */
    private fun oneOffs(
        rule: ReminderRule,
        snoozed: Map<Pair<String, LocalDateTime>, Snooze>,
        now: Instant,
        end: Instant,
        zone: TimeZone,
    ): List<PlannedReminder> = buildList {
        // Start a day early: a dose at 23:55 yesterday can still have its follow-up after midnight.
        var date = now.toLocalDateTime(zone).date.minus(1, DateTimeUnit.DAY)
        val lastDate = end.toLocalDateTime(zone).date
        while (date <= lastDate) {
            for (time in rule.timesOn(date)) {
                val occurrence = LocalDateTime(date, time)
                if (occurrence in rule.done) continue
                val first = occurrence.toInstant(zone)
                val snooze = snoozed[rule.key to occurrence]
                if (snooze != null) {
                    // A snooze replaces the first reminder and the follow-up of this occurrence.
                    if (snooze.until > now && snooze.until <= end) add(planned(rule, occurrence, Attempt.Snoozed, snooze.until, zone, rule.text))
                    continue
                }
                if (first > now && first <= end) add(planned(rule, occurrence, Attempt.First, first, zone, rule.text))
                rule.followUp?.let { followUp ->
                    val at = first + followUp.after
                    if (at > now && at <= end) add(planned(rule, occurrence, Attempt.FollowUp, at, zone, followUp.text))
                }
            }
            date = date.plus(1, DateTimeUnit.DAY)
        }
    }

    /** iOS: one repeating trigger per time of day, so a whole day of water reminders uses only a few slots. */
    private fun dailyRepeating(
        rule: ReminderRule,
        schedule: ReminderSchedule.Interval,
        now: Instant,
        zone: TimeZone,
    ): List<PlannedReminder> {
        val today = now.toLocalDateTime(zone).date
        return schedule.times().map { time ->
            val todayAt = LocalDateTime(today, time).toInstant(zone)
            val date = if (todayAt > now) today else today.plus(1, DateTimeUnit.DAY)
            val local = LocalDateTime(date, time)
            planned(rule, local, Attempt.Daily, local.toInstant(zone), zone, rule.text).copy(repeatsDaily = true)
        }
    }

    private fun planned(
        rule: ReminderRule,
        occurrence: LocalDateTime,
        attempt: Attempt,
        at: Instant,
        zone: TimeZone,
        text: ReminderText,
    ) = PlannedReminder(
        id = ReminderId(rule.key, occurrence, attempt),
        channel = rule.channel,
        at = at,
        local = at.toLocalDateTime(zone),
        text = text,
        buttons = rule.buttons,
        sound = rule.sound,
    )

    private fun ReminderRule.timesOn(date: LocalDate): List<LocalTime> = when (val schedule = schedule) {
        is ReminderSchedule.Daily -> {
            val inRange = date >= schedule.startDate && (schedule.endDate == null || date <= schedule.endDate)
            if (inRange && date.dayOfWeek in schedule.days) schedule.times.distinct().sorted() else emptyList()
        }
        is ReminderSchedule.Interval -> schedule.times()
        is ReminderSchedule.ExactDates -> schedule.occurrences
            .filter { it.date == date }
            .map { it.time }
            .distinct()
            .sorted()
    }

    /** True when the rule still has reminders after the planned window, so the plan will run out. */
    private fun ReminderRule.continuesAfter(end: Instant, zone: TimeZone, capacity: ReminderCapacity): Boolean =
        when (val schedule = schedule) {
            is ReminderSchedule.Daily -> schedule.days.isNotEmpty() && schedule.times.isNotEmpty() &&
                (schedule.endDate == null || schedule.endDate >= end.toLocalDateTime(zone).date)
            is ReminderSchedule.Interval -> !capacity.repeatingTriggers && schedule.times().isNotEmpty()
            is ReminderSchedule.ExactDates -> schedule.occurrences.any { it.toInstant(zone) > end }
        }
}

/** The times of day of an interval rule, for example 08:00, 10:00 ... 22:00. */
fun ReminderSchedule.Interval.times(): List<LocalTime> {
    if (everyMinutes <= 0) return emptyList()
    val start = from.hour * 60 + from.minute
    val last = until.hour * 60 + until.minute
    if (last < start) return emptyList()
    return (start..last step everyMinutes).map { LocalTime(it / 60, it % 60) }
}
