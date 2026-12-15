package app.daylo.core.reminders

import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/** Each channel has its own sound and importance on the phone. */
enum class ReminderChannel {
    /** Loud: doses must not be missed. */
    Medicine,

    /** Alarm-style strong alert for critical doses. */
    MedicineAlert,

    /** Silent-bypass loud prayer alarm (plays on alarm stream even when phone is silent). */
    PrayerAlert,

    /** Standard prayer notification respecting phone ringer mode. */
    Prayer,

    /** Quiet. */
    Water,

    /** Normal: a bill is due soon. */
    Bills,

    /** Notes from Daylo itself, such as "open Daylo to keep reminders on". */
    General,
}

/** The buttons on a notification. */
enum class ReminderAction { Taken, Snooze, Skip, Stop }

/** Sound style played for a notification or alarm. */
enum class ReminderSound { Default, Takbeer, SystemAlarm }

data class ReminderText(val title: String, val body: String)

data class ReminderButton(val action: ReminderAction, val title: String)

/** When a rule fires, in local time, so "08:00" stays 08:00 after travelling or a clock change. */
sealed interface ReminderSchedule {
    /** At each of [times] on [days], from [startDate] to [endDate] (both included; no end when null). */
    data class Daily(
        val times: List<LocalTime>,
        val days: Set<DayOfWeek>,
        val startDate: LocalDate,
        val endDate: LocalDate? = null,
    ) : ReminderSchedule

    /** Every day, every [everyMinutes] from [from] up to and including [until]. */
    data class Interval(
        val everyMinutes: Int,
        val from: LocalTime,
        val until: LocalTime,
    ) : ReminderSchedule

    /** Explicit local date-times (used for daily shifting prayer times over the planning horizon). */
    data class ExactDates(val occurrences: List<LocalDateTime>) : ReminderSchedule
}

/** A second reminder [after] the first one when nothing was done about it. */
data class FollowUp(val after: Duration, val text: ReminderText)

/**
 * Something a feature wants to be reminded about.
 * [key] is "<owner>:<id>" (for example "medicine:12"); the owner is the [ReminderSource] that handles its buttons.
 * [done] lists occurrences that need no reminder any more (taken or skipped).
 */
data class ReminderRule(
    val key: String,
    val channel: ReminderChannel,
    val schedule: ReminderSchedule,
    val text: ReminderText,
    val buttons: List<ReminderButton> = emptyList(),
    val followUp: FollowUp? = null,
    val done: Set<LocalDateTime> = emptySet(),
    val sound: ReminderSound = ReminderSound.Default,
) {
    val owner: String get() = key.substringBefore(':')
}

/** A reminder was put off until [until]. */
data class Snooze(val ruleKey: String, val occurrence: LocalDateTime, val until: Instant)

enum class Attempt(val code: String) {
    First("1"),
    FollowUp("2"),
    Snoozed("z"),

    /** A trigger that repeats every day at the same time (iOS, water). */
    Daily("d"),
}

/**
 * Names one notification: which rule, which occurrence (the local time it was planned for) and which attempt.
 * It travels through the phone's alarm and notification systems as text, see [encode].
 */
data class ReminderId(val ruleKey: String, val occurrence: LocalDateTime, val attempt: Attempt) {
    val owner: String get() = ruleKey.substringBefore(':')

    /** Same for every attempt of one occurrence. */
    val occurrenceKey: String get() = "$ruleKey|$occurrence"

    fun encode(): String = "$occurrenceKey|${attempt.code}"

    /** Every id this occurrence can have, to clear all of its notifications at once. */
    fun allAttempts(): List<ReminderId> = Attempt.entries.map { copy(attempt = it) }

    companion object {
        fun decode(text: String?): ReminderId? {
            val parts = text?.split('|') ?: return null
            if (parts.size != 3) return null
            val occurrence = runCatching { LocalDateTime.parse(parts[1]) }.getOrNull() ?: return null
            val attempt = Attempt.entries.firstOrNull { it.code == parts[2] } ?: return null
            return ReminderId(parts[0], occurrence, attempt)
        }
    }
}

/** One notification to schedule. [local] is [at] in the phone's time zone when planned. */
data class PlannedReminder(
    val id: ReminderId,
    val channel: ReminderChannel,
    val at: Instant,
    val local: LocalDateTime,
    val text: ReminderText,
    val buttons: List<ReminderButton> = emptyList(),
    val repeatsDaily: Boolean = false,
    val sound: ReminderSound = ReminderSound.Default,
)

/**
 * What the phone can hold.
 * Android: no real limit, so plan a short [horizon] and plan again often.
 * iOS: at most 64 waiting notifications, and daily repeating triggers are allowed.
 */
data class ReminderCapacity(
    val horizon: Duration,
    val maxPending: Int?,
    val repeatingTriggers: Boolean,
)
