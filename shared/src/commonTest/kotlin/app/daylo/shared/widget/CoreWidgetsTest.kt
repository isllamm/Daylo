package app.daylo.shared.widget

import app.daylo.core.common.Money
import app.daylo.core.lock.AppLock
import app.daylo.core.lock.AppLockSettings
import app.daylo.core.lock.DeviceLock
import app.daylo.core.lock.LockSupport
import app.daylo.core.testing.TestAppClock
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.bills.api.BillsToday
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.expenses.api.SafeToSpendGlance
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.medicine.api.PlannedDose
import app.daylo.feature.medicine.api.RefillNeeded
import app.daylo.feature.prayer.api.NextPrayerInfo
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.api.PrayerTimeSlot
import app.daylo.feature.prayer.api.PrayerToday
import app.daylo.feature.rituals.api.DailyTaskSummary
import app.daylo.feature.rituals.api.HabitWeekSummary
import app.daylo.feature.rituals.api.RitualsToday
import app.daylo.feature.water.api.WaterDay
import app.daylo.feature.water.api.WaterToday
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.YearMonth

class CoreWidgetsTest {
    private val today = LocalDate(2026, 12, 26)
    private val clock = TestAppClock(LocalDateTime(2026, 12, 26, 12, 0))

    @Test
    fun prayerStateFiltersOutSunriseAndMarksNext() {
        val summary = PrayerDaySummary(
            date = today,
            cityId = "cairo",
            cityNameEn = "Cairo",
            cityNameAr = "القاهرة",
            slots = listOf(
                PrayerTimeSlot(PrayerName.Fajr, LocalTime(5, 15), prayed = true),
                PrayerTimeSlot(PrayerName.Sunrise, LocalTime(6, 48), prayed = false),
                PrayerTimeSlot(PrayerName.Dhuhr, LocalTime(11, 56), prayed = true),
                PrayerTimeSlot(PrayerName.Asr, LocalTime(14, 42), prayed = false),
                PrayerTimeSlot(PrayerName.Maghrib, LocalTime(17, 2), prayed = false),
                PrayerTimeSlot(PrayerName.Isha, LocalTime(18, 26), prayed = false),
            ),
            next = NextPrayerInfo(PrayerName.Asr, today, LocalTime(14, 42)),
            prayedCount = 2,
            obligatoryCount = 5,
        )
        val state = PrayerWidgetState.of(today, locked = false, summary)
        assertEquals(5, state.slots.size)
        assertEquals(2, state.prayedCount)
        assertEquals(PrayerName.Asr, state.slots.first { it.isNext }.prayer)
        assertFalse(state.slots.any { it.prayer == PrayerName.Sunrise })
    }

    @Test
    fun waterStateClampsProgressAndTracksGoal() {
        val halfway = WaterWidgetState.of(today, locked = false, WaterDay(today, 1250, 2500))
        assertEquals(0.5f, halfway.progress)
        assertEquals(50, halfway.percent)
        assertEquals(1250, halfway.remainingMl)
        assertFalse(halfway.goalReached)

        val exceeded = WaterWidgetState.of(today, locked = false, WaterDay(today, 3000, 2500))
        assertEquals(1f, exceeded.progress)
        assertEquals(100, exceeded.percent)
        assertEquals(0, exceeded.remainingMl)
        assertTrue(exceeded.goalReached)
    }

    @Test
    fun medicineStatePrioritizesOpenDosesAndCapsAtThree() {
        val day = MedicineDay(
            date = today,
            hasMedicines = true,
            doses = listOf(
                PlannedDose(1, "Vitamin D", "1 pill", LocalTime(8, 0), DoseStatus.Taken),
                PlannedDose(2, "Iron", "1 pill", LocalTime(14, 0), DoseStatus.Open),
                PlannedDose(3, "Heart", "1 pill", LocalTime(20, 0), DoseStatus.Open, strongAlert = true),
                PlannedDose(4, "Zinc", "1 pill", LocalTime(10, 0), DoseStatus.Open),
            ),
            refills = listOf(RefillNeeded(3, "Heart", 2)),
        )
        val state = MedicineWidgetState.of(today, locked = false, day)
        assertEquals(3, state.doses.size)
        assertEquals("Heart", state.doses[0].name)
        assertEquals("Zinc", state.doses[1].name)
        assertEquals("Iron", state.doses[2].name)
        assertEquals(1, state.takenCount)
        assertEquals(4, state.totalCount)
        assertEquals(1, state.refillCount)
        assertFalse(state.allDone)

        val doneDay = day.copy(doses = day.doses.map { it.copy(status = DoseStatus.Taken) })
        assertTrue(MedicineWidgetState.of(today, locked = false, doneDay).allDone)
    }

    @Test
    fun moneyStatePrefersSafeToSpendAndFallsBackToMonthTotal() {
        val bill = BillDue(9, "Internet", Money.pounds(650), LocalDate(2026, 12, 29))
        val laterBill = BillDue(10, "Rent", Money.pounds(5000), LocalDate(2027, 1, 10))
        val safe = SafeToSpendGlance(
            safeToday = Money.pounds(300),
            monthlyBudget = Money.pounds(9000),
            cycleSpent = Money.pounds(2000),
            dayOfCycle = 10,
            totalDaysInCycle = 30,
            cycleStartDay = 1,
            onTrack = true,
        )
        val withBudget = MoneyWidgetState.of(today, locked = false, safe, Money.pounds(2000), listOf(laterBill, bill))
        assertTrue(withBudget.hasBudget)
        assertEquals(Money.pounds(300), withBudget.safeToday)
        assertEquals(9L, withBudget.nextBill?.billId)

        val withoutBudget = MoneyWidgetState.of(today, locked = false, null, Money.pounds(1750), listOf(laterBill))
        assertFalse(withoutBudget.hasBudget)
        assertEquals(Money.pounds(1750), withoutBudget.monthTotal)
        assertNull(withoutBudget.nextBill)
    }

    @Test
    fun tasksStatePutsIncompleteFirstAndCapsAtFour() {
        val tasks = listOf(
            DailyTaskSummary(1, "Done A", today, done = true),
            DailyTaskSummary(2, "Open B", today, done = false),
            DailyTaskSummary(3, "Open C", today, done = false),
            DailyTaskSummary(4, "Open D", today, done = false),
            DailyTaskSummary(5, "Open E", today, done = false),
        )
        val state = TasksWidgetState.of(today, locked = false, tasks, focusMinutesToday = 45)
        assertEquals(4, state.tasks.size)
        assertTrue(state.tasks.none { it.done })
        assertEquals(1, state.doneCount)
        assertEquals(5, state.totalCount)
        assertEquals(45, state.focusMinutesToday)
    }

    @Test
    fun launchTargetRoundTripsThroughId() {
        WidgetLaunchTarget.entries.forEach { target ->
            assertEquals(target, WidgetLaunchTarget.fromId(target.id))
        }
        assertNull(WidgetLaunchTarget.fromId("unknown"))
        assertNull(WidgetLaunchTarget.fromId(null))
    }

    @Test
    fun coreWidgetActionsWorkWhenUnlockedAndBlockWhenLocked() = runTest {
        val lockOn = MutableStateFlow(false)
        val lock = AppLock(
            settings = object : AppLockSettings {
                override val isOn: Flow<Boolean> = lockOn
                override suspend fun setOn(on: Boolean) { lockOn.value = on }
            },
            device = object : DeviceLock {
                override suspend fun support(): LockSupport = LockSupport.Ready
                override suspend fun confirm(): Boolean = true
                override fun hidePreviews(hide: Boolean) = Unit
            },
            clock = clock,
        )

        var lastWater = 0
        var lastPrayer: PrayerName? = null
        var lastDoseId = 0L
        var lastExpense: Pair<Money, String>? = null
        var lastPaidBill = 0L
        var lastTask: Pair<Long, Boolean>? = null

        val sources = CoreWidgetSources(
            medicine = object : MedicineToday {
                override fun observeDay(date: LocalDate) = flowOf(MedicineDay(date, false, emptyList(), emptyList()))
                override suspend fun markTaken(medicineId: Long, date: LocalDate, time: LocalTime) { lastDoseId = medicineId }
            },
            water = object : WaterToday {
                override fun observeDay(date: LocalDate) = flowOf(WaterDay(date, 0, 2500))
                override suspend fun add(amountMl: Int): Long { lastWater = amountMl; return 1L }
            },
            bills = object : BillsToday {
                override fun observeDue(until: LocalDate) = flowOf(emptyList<BillDue>())
                override suspend fun markPaid(billId: Long) { lastPaidBill = billId }
            },
            prayer = object : PrayerToday {
                override fun observeDay(date: LocalDate) = flowOf(
                    PrayerDaySummary(date, "cairo", "Cairo", "القاهرة", emptyList(), null, 0, 5),
                )
                override suspend fun setPrayed(date: LocalDate, prayer: PrayerName, prayed: Boolean) { lastPrayer = prayer }
            },
            expenses = object : ExpensesToday {
                override fun observeMonthTotal(month: YearMonth) = flowOf(Money.Zero)
                override suspend fun addQuickExpense(amount: Money, note: String, date: LocalDate): Long {
                    lastExpense = amount to note
                    return 1L
                }
            },
            rituals = object : RitualsToday {
                override fun observeTasks(date: LocalDate) = flowOf(emptyList<DailyTaskSummary>())
                override fun observeUnfinishedCount(beforeDate: LocalDate) = flowOf(0)
                override fun observeFocusMinutesBetween(from: LocalDate, to: LocalDate) = flowOf(0)
                override fun observeHabitsSummary(from: LocalDate, to: LocalDate, today: LocalDate) = flowOf(emptyList<HabitWeekSummary>())
                override suspend fun toggleTask(id: Long, done: Boolean) { lastTask = id to done }
                override suspend fun addTask(title: String, date: LocalDate, anchorPrayer: String?) = 1L
                override suspend fun carryOverUnfinished(beforeDate: LocalDate, targetDate: LocalDate) = Unit
            },
            lock = lock,
            clock = clock,
        )

        // Unlocked: all mutations execute.
        assertTrue(sources.addWater(250))
        assertEquals(250, lastWater)
        assertTrue(sources.togglePrayer(today.toEpochDays(), PrayerName.Fajr.name, true))
        assertEquals(PrayerName.Fajr, lastPrayer)
        assertTrue(sources.takeDose(7L, today.toEpochDays(), 9, 30))
        assertEquals(7L, lastDoseId)
        assertTrue(sources.logQuickExpense(Money.pounds(85).piasters, "Coffee"))
        assertEquals(Money.pounds(85) to "Coffee", lastExpense)
        assertTrue(sources.markBillPaid(12L))
        assertEquals(12L, lastPaidBill)
        assertTrue(sources.toggleTask(3L, true))
        assertEquals(3L to true, lastTask)

        // Locked: all mutations are refused and nothing changes.
        lockOn.value = true
        lastWater = 0
        lastPrayer = null
        lastDoseId = 0L
        lastExpense = null
        lastPaidBill = 0L
        lastTask = null

        assertFalse(sources.addWater(500))
        assertFalse(sources.togglePrayer(today.toEpochDays(), PrayerName.Asr.name, true))
        assertFalse(sources.takeDose(8L, today.toEpochDays(), 14, 0))
        assertFalse(sources.logQuickExpense(Money.pounds(200).piasters, "Fuel"))
        assertFalse(sources.markBillPaid(13L))
        assertFalse(sources.toggleTask(4L, true))

        assertEquals(0, lastWater)
        assertNull(lastPrayer)
        assertEquals(0L, lastDoseId)
        assertNull(lastExpense)
        assertEquals(0L, lastPaidBill)
        assertNull(lastTask)
    }
}
