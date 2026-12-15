package app.daylo.core.reminders

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

class ReminderPlannerTest {
    private val zone = TimeZone.UTC
    private val android = ReminderCapacity(horizon = 3.days, maxPending = null, repeatingTriggers = false)
    private val ios = ReminderCapacity(horizon = 14.days, maxPending = 64, repeatingTriggers = true)
    private val keepAlive = ReminderText("Open Daylo", "to keep reminders on")
    private val now = LocalDateTime(2026, 12, 10, 7, 0).toInstant(zone)

    private fun medicine(id: Int, vararg times: LocalTime, done: Set<LocalDateTime> = emptySet()) = ReminderRule(
        key = "medicine:$id",
        channel = ReminderChannel.Medicine,
        schedule = ReminderSchedule.Daily(times.toList(), DayOfWeek.entries.toSet(), LocalDate(2026, 1, 1)),
        text = ReminderText("Time for $id", ""),
        followUp = FollowUp(15.minutes, ReminderText("Still to take: $id", "")),
        done = done,
    )

    private val water = ReminderRule(
        key = "water:1",
        channel = ReminderChannel.Water,
        schedule = ReminderSchedule.Interval(120, LocalTime(8, 0), LocalTime(22, 0)),
        text = ReminderText("Drink water", ""),
    )

    @Test
    fun aDoseGetsAReminderAndAFollowUp() {
        val plan = ReminderPlanner.plan(listOf(medicine(1, LocalTime(8, 0))), emptyList(), now, zone, android, null)
        val today = plan.filter { it.id.occurrence == LocalDateTime(2026, 12, 10, 8, 0) }
        assertEquals(listOf(Attempt.First, Attempt.FollowUp), today.map { it.id.attempt })
        assertEquals(LocalDateTime(2026, 12, 10, 8, 15), today[1].local)
        assertTrue(plan.all { it.at > now && it.at <= now + 3.days })
    }

    @Test
    fun aTakenDoseIsNotReminded() {
        val done = setOf(LocalDateTime(2026, 12, 10, 8, 0))
        val plan = ReminderPlanner.plan(listOf(medicine(1, LocalTime(8, 0), done = done)), emptyList(), now, zone, android, null)
        assertTrue(plan.none { it.id.occurrence == LocalDateTime(2026, 12, 10, 8, 0) })
        assertTrue(plan.any { it.id.occurrence == LocalDateTime(2026, 12, 11, 8, 0) })
    }

    @Test
    fun aSnoozeReplacesTheReminderAndTheFollowUp() {
        val at = LocalDateTime(2026, 12, 10, 8, 0)
        val nowAfterFirst = LocalDateTime(2026, 12, 10, 8, 1).toInstant(zone)
        val snooze = Snooze("medicine:1", at, nowAfterFirst + 10.minutes)
        val plan = ReminderPlanner.plan(listOf(medicine(1, LocalTime(8, 0))), listOf(snooze), nowAfterFirst, zone, android, null)
        val thisDose = plan.filter { it.id.occurrence == at }
        assertEquals(listOf(Attempt.Snoozed), thisDose.map { it.id.attempt })
        assertEquals(LocalDateTime(2026, 12, 10, 8, 11), thisDose.single().local)
    }

    @Test
    fun aDoseJustBeforeMidnightKeepsItsFollowUpAfterMidnight() {
        val justAfterMidnight = LocalDateTime(2026, 12, 11, 0, 1).toInstant(zone)
        val plan = ReminderPlanner.plan(listOf(medicine(1, LocalTime(23, 55))), emptyList(), justAfterMidnight, zone, android, null)
        val followUp = plan.first()
        assertEquals(Attempt.FollowUp, followUp.id.attempt)
        assertEquals(LocalDateTime(2026, 12, 10, 23, 55), followUp.id.occurrence)
    }

    @Test
    fun intervalTimesIncludeTheLastOne() {
        val times = (water.schedule as ReminderSchedule.Interval).times()
        assertEquals(8, times.size)
        assertEquals(LocalTime(8, 0), times.first())
        assertEquals(LocalTime(22, 0), times.last())
    }

    @Test
    fun onIosWaterUsesOneRepeatingTriggerPerTime() {
        val plan = ReminderPlanner.plan(listOf(water), emptyList(), now, zone, ios, keepAlive)
        assertEquals(8, plan.size)
        assertTrue(plan.all { it.repeatsDaily && it.id.attempt == Attempt.Daily })
    }

    @Test
    fun onIosThePlanFitsIn64AndEndsWithTheKeepAliveNotice() {
        val rules = listOf(medicine(1, LocalTime(8, 0), LocalTime(20, 0)), medicine(2, LocalTime(14, 0)), water)
        val plan = ReminderPlanner.plan(rules, emptyList(), now, zone, ios, keepAlive)
        assertEquals(64, plan.size)
        val last = plan.last()
        assertEquals(ReminderChannel.General, last.channel)
        assertEquals(ReminderPlanner.KEEP_ALIVE_KEY, last.id.ruleKey)
        assertTrue(plan.dropLast(1).filter { !it.repeatsDaily }.all { it.at < last.at })
    }

    @Test
    fun onIosMedicineComesBeforeWater() {
        // 6 doses a day with follow-ups use 12 slots a day: 3 days need 36, so water's 8 still fit (36 + 8 <= 63).
        val busy = medicine(1, *(8..18 step 2).map { LocalTime(it, 30) }.toTypedArray())
        val plan = ReminderPlanner.plan(listOf(busy, water), emptyList(), now, zone, ios, keepAlive)
        assertEquals(8, plan.count { it.channel == ReminderChannel.Water })

        // 12 doses a day need 72 slots for 3 days: water gives way.
        val busier = medicine(2, *(0..22 step 2).map { LocalTime(it, 30) }.toTypedArray())
        val crowded = ReminderPlanner.plan(listOf(busier, water), emptyList(), now, zone, ios, keepAlive)
        assertEquals(0, crowded.count { it.channel == ReminderChannel.Water })
        assertEquals(64, crowded.size)
    }

    @Test
    fun strongMedicineAlertsKeepIosPriorityAndFollowUps() {
        val strong = ReminderRule(
            key = "medicine:9",
            channel = ReminderChannel.MedicineAlert,
            schedule = ReminderSchedule.Daily(
                (8..20 step 2).map { LocalTime(it, 0) },
                DayOfWeek.entries.toSet(),
                LocalDate(2026, 1, 1),
            ),
            text = ReminderText("Time for Heart Pill", "1 tablet"),
            followUp = FollowUp(15.minutes, ReminderText("Still to take: Heart Pill", "1 tablet")),
        )
        val androidPlan = ReminderPlanner.plan(listOf(strong), emptyList(), now, zone, android, null)
        val firstDay = androidPlan.filter { it.id.occurrence == LocalDateTime(2026, 12, 10, 8, 0) }
        assertEquals(listOf(Attempt.First, Attempt.FollowUp), firstDay.map { it.id.attempt })
        assertTrue(firstDay.all { it.channel == ReminderChannel.MedicineAlert })

        // 7 doses * 2 * 3 days = 42 slots (< 63): water still fits; if pushed over 63 with 12 doses, water gives way.
        val busyStrong = ReminderRule(
            key = "medicine:10",
            channel = ReminderChannel.MedicineAlert,
            schedule = ReminderSchedule.Daily(
                (0..22 step 2).map { LocalTime(it, 30) },
                DayOfWeek.entries.toSet(),
                LocalDate(2026, 1, 1),
            ),
            text = ReminderText("Critical Pill", ""),
            followUp = FollowUp(15.minutes, ReminderText("Still to take: Critical Pill", "")),
        )
        val crowded = ReminderPlanner.plan(listOf(busyStrong, water), emptyList(), now, zone, ios, keepAlive)
        assertEquals(0, crowded.count { it.channel == ReminderChannel.Water })
        assertTrue(crowded.count { it.channel == ReminderChannel.MedicineAlert } >= 63)
    }

    @Test
    fun exactDatesPlanShiftingDailyTimesCarrySoundAndKeepIosPriority() {
        val fajrOccurrences = listOf(
            LocalDateTime(2026, 12, 10, 5, 10),
            LocalDateTime(2026, 12, 11, 5, 11),
            LocalDateTime(2026, 12, 12, 5, 12),
            LocalDateTime(2026, 12, 15, 5, 15),
        )
        val prayerAlert = ReminderRule(
            key = "prayer:Fajr",
            channel = ReminderChannel.PrayerAlert,
            schedule = ReminderSchedule.ExactDates(fajrOccurrences),
            text = ReminderText("Fajr", "Takbeer"),
            sound = ReminderSound.Takbeer,
        )
        val androidPlan = ReminderPlanner.plan(listOf(prayerAlert), emptyList(), now, zone, android, null)
        assertEquals(
            listOf(LocalDateTime(2026, 12, 11, 5, 11), LocalDateTime(2026, 12, 12, 5, 12)),
            androidPlan.map { it.local },
        )
        assertTrue(androidPlan.all { it.sound == ReminderSound.Takbeer && it.channel == ReminderChannel.PrayerAlert })

        // On iOS, PrayerAlert slots within 3 days reserve space ahead of repeating water reminders.
        val manyPrayerSlots = (0..11).flatMap { hour ->
            listOf(
                LocalDateTime(2026, 12, 10, 8 + hour % 12, 0),
                LocalDateTime(2026, 12, 11, 8 + hour % 12, 1),
                LocalDateTime(2026, 12, 12, 8 + hour % 12, 2),
            )
        }.distinct() + (0..29).map { dayOffset ->
            LocalDateTime(2026, 12, 10, 23, 59 - dayOffset)
        }
        val busyPrayer = prayerAlert.copy(schedule = ReminderSchedule.ExactDates(manyPrayerSlots))
        val crowded = ReminderPlanner.plan(listOf(busyPrayer, water), emptyList(), now, zone, ios, keepAlive)
        assertTrue(crowded.any { it.channel == ReminderChannel.PrayerAlert })
        assertTrue(crowded.size <= 64)
    }

    @Test
    fun nothingToRemindMeansNoKeepAliveNotice() {
        val plan = ReminderPlanner.plan(emptyList(), emptyList(), now, zone, ios, keepAlive)
        assertTrue(plan.isEmpty())
    }
}
