package app.daylo.feature.today.presentation

import app.cash.turbine.test
import app.daylo.core.common.Money
import app.daylo.core.testing.FakeNotificationAccess
import app.daylo.core.testing.FakeSettingsRepository
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.bills.api.BillsToday
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.medicine.api.PlannedDose
import app.daylo.feature.prayer.api.NextPrayerInfo
import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.api.PrayerToday
import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.reading.api.ReadingDefaults
import app.daylo.feature.reading.api.ReadingToday
import app.daylo.feature.rituals.api.DailyTaskSummary
import app.daylo.feature.rituals.api.HabitWeekSummary
import app.daylo.feature.rituals.api.RitualsToday
import app.daylo.feature.today.domain.repository.TodayNotificationGateway
import app.daylo.feature.today.domain.rules.Greeting
import app.daylo.feature.today.domain.usecase.AddWaterFromTodayUseCase
import app.daylo.feature.today.domain.usecase.CarryOverTasksToTomorrowUseCase
import app.daylo.feature.today.domain.usecase.CheckTodayNotificationsUseCase
import app.daylo.feature.today.domain.usecase.ConfirmCaptureFromTodayUseCase
import app.daylo.feature.today.domain.usecase.DismissCaptureFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ObserveHiddenModulesUseCase
import app.daylo.feature.today.domain.usecase.ObserveReadingNowUseCase
import app.daylo.feature.today.domain.usecase.ObserveTodayDashboardUseCase
import app.daylo.feature.today.domain.usecase.PayBillFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ReadPagesFromTodayUseCase
import app.daylo.feature.today.domain.usecase.RequestTodayNotificationsUseCase
import app.daylo.feature.today.domain.usecase.TakeDoseFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ToggleHomeModuleUseCase
import app.daylo.feature.today.domain.usecase.TogglePrayerFromTodayUseCase
import app.daylo.feature.today.domain.usecase.ToggleTaskFromTodayUseCase
import app.daylo.feature.water.api.WaterDay
import app.daylo.feature.water.api.WaterToday
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.YearMonth

class TodayStoreTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 8, 30))
    private val medicine = FakeMedicineToday()
    private val water = FakeWaterToday()
    private val expenses = FakeExpensesToday()
    private val reading = FakeReadingToday()
    private val bills = FakeBillsToday()
    private val prayer = FakePrayerToday()
    private val rituals = FakeRitualsToday()

    private fun createStore(
        notifications: FakeNotificationAccess = FakeNotificationAccess(),
        scope: CoroutineScope,
    ): TodayStore {
        val gateway = object : TodayNotificationGateway {
            override suspend fun isAllowed(): Boolean = notifications.isAllowed()
            override suspend fun request(openSettingsIfBlocked: Boolean): Boolean = notifications.request(openSettingsIfBlocked)
        }
        val settingsRepo = FakeSettingsRepository()
        return TodayStore(
            clock = clock,
            observeDashboard = ObserveTodayDashboardUseCase(medicine, water, expenses, bills, prayer, rituals),
            observeReadingNow = ObserveReadingNowUseCase(reading),
            observeHiddenModules = ObserveHiddenModulesUseCase(settingsRepo),
            toggleHomeModule = ToggleHomeModuleUseCase(settingsRepo),
            togglePrayer = TogglePrayerFromTodayUseCase(prayer),
            toggleTask = ToggleTaskFromTodayUseCase(rituals),
            carryOverTasks = CarryOverTasksToTomorrowUseCase(rituals),
            confirmCapture = ConfirmCaptureFromTodayUseCase(expenses),
            dismissCapture = DismissCaptureFromTodayUseCase(expenses),
            takeDose = TakeDoseFromTodayUseCase(medicine),
            addWater = AddWaterFromTodayUseCase(water),
            payBill = PayBillFromTodayUseCase(bills),
            readPages = ReadPagesFromTodayUseCase(reading),
            checkNotifications = CheckTodayNotificationsUseCase(gateway),
            requestNotifications = RequestTodayNotificationsUseCase(gateway),
        ).apply { attach(scope) }
    }

    @Test
    fun showsTheBookBeingReadAndAddsPages() = runStoreTest {
        val store = createStore(scope = backgroundScope)
        assertEquals(null, store.state.value.readingNow)
        reading.book.value = BookNow(4, "Meditations", "Marcus Aurelius", currentPage = 112, totalPages = 254)
        assertEquals("Meditations", store.state.value.readingNow?.title)

        store.onIntent(TodayIntent.ReadPages(4))
        assertEquals(122, store.state.value.readingNow?.currentPage)
        assertEquals(false, store.state.value.readingBusy)
    }

    @Test
    fun showsThisMonthsSpendAndBillsDueThisWeek() = runStoreTest {
        expenses.totals[YearMonth(2026, 12)] = Money.pounds(1_250)
        bills.bills.value = listOf(
            BillDue(1, "Rent", Money.pounds(5_000), LocalDate(2026, 12, 9)),
            BillDue(2, "Internet", Money.pounds(450), LocalDate(2026, 12, 17)),
            BillDue(3, "Gym", Money.pounds(600), LocalDate(2026, 12, 18)),
        )
        val state = createStore(scope = backgroundScope).state.value
        assertEquals(Money.pounds(1_250), state.monthSpend)
        assertEquals(listOf(1L, 2L), state.billsDue.map { it.billId })
    }

    @Test
    fun payingABillMarksItPaidAndSaysSo() = runStoreTest {
        bills.bills.value = listOf(BillDue(7, "Internet", Money.pounds(450), LocalDate(2026, 12, 10)))
        val store = createStore(scope = backgroundScope)
        store.effects.test {
            store.onIntent(TodayIntent.PayBill(7))
            assertEquals(TodayEffect.BillPaid, awaitItem())
        }
        assertEquals(listOf(7L), bills.paid)
        assertTrue(store.state.value.billsDue.isEmpty())
        assertTrue(store.state.value.payingBills.isEmpty())
    }

    @Test
    fun showsTheDateAndAMorningGreeting() = runStoreTest {
        val state = createStore(scope = backgroundScope).state.value
        assertEquals(Greeting.Morning, state.greeting)
        assertEquals(LocalDate(2026, 12, 10), state.date)
    }

    @Test
    fun refreshPicksUpTheNewDay() = runStoreTest {
        val store = createStore(scope = backgroundScope)
        clock.instant = TestAppClock(LocalDateTime(2026, 12, 11, 23, 0)).instant
        store.onIntent(TodayIntent.Refresh)
        assertEquals(Greeting.Night, store.state.value.greeting)
        assertEquals(LocalDate(2026, 12, 11), store.state.value.medicine?.date)
        assertEquals(LocalDate(2026, 12, 11), store.state.value.water?.date)
    }

    @Test
    fun takeMarksTheDoseAndSaysSo() = runStoreTest {
        val store = createStore(scope = backgroundScope)
        assertEquals(DoseStatus.Open, store.state.value.medicine?.doses?.single()?.status)
        store.effects.test {
            store.onIntent(TodayIntent.TakeDose(1, LocalTime(8, 0)))
            assertEquals(TodayEffect.DoseTaken("Vitamin D"), awaitItem())
        }
        assertEquals(DoseStatus.Taken, store.state.value.medicine?.doses?.single()?.status)
    }

    @Test
    fun quickWaterAddsToTheTotal() = runStoreTest {
        val store = createStore(scope = backgroundScope)
        store.onIntent(TodayIntent.AddWater(250))
        assertEquals(250, store.state.value.water?.totalMl)
    }

    @Test
    fun showsWhenNotificationsAreOff() = runStoreTest {
        assertTrue(createStore(FakeNotificationAccess(allowed = false), backgroundScope).state.value.notificationsOff)
    }

    @Test
    fun settingsButtonSendsANavigationEffect() = runStoreTest {
        val store = createStore(scope = backgroundScope)
        store.effects.test {
            store.onIntent(TodayIntent.OpenSettings)
            assertEquals(TodayEffect.OpenSettings, awaitItem())
            store.onIntent(TodayIntent.OpenPrayer)
            assertEquals(TodayEffect.OpenPrayer, awaitItem())
            store.onIntent(TodayIntent.OpenAssistant)
            assertEquals(TodayEffect.OpenAssistant, awaitItem())
        }
        assertEquals(PrayerName.Dhuhr, store.state.value.prayer?.next?.prayer)
    }

    @Test
    fun greetingFollowsTheHour() {
        assertEquals(Greeting.Night, Greeting.forHour(4))
        assertEquals(Greeting.Morning, Greeting.forHour(5))
        assertEquals(Greeting.Afternoon, Greeting.forHour(12))
        assertEquals(Greeting.Evening, Greeting.forHour(17))
        assertEquals(Greeting.Night, Greeting.forHour(22))
    }

    private class FakeMedicineToday : MedicineToday {
        private val taken = MutableStateFlow(false)
        override fun observeDay(date: LocalDate): Flow<MedicineDay> = taken.map { isTaken ->
            val status = if (isTaken) DoseStatus.Taken else DoseStatus.Open
            MedicineDay(date, hasMedicines = true, doses = listOf(PlannedDose(1, "Vitamin D", "", LocalTime(8, 0), status)), refills = emptyList())
        }

        override suspend fun markTaken(medicineId: Long, date: LocalDate, time: LocalTime) {
            taken.value = true
        }
    }

    private class FakeWaterToday : WaterToday {
        private val total = MutableStateFlow(0)
        override fun observeDay(date: LocalDate): Flow<WaterDay> = total.map { WaterDay(date, it, 2500) }
        override suspend fun add(amountMl: Int): Long {
            total.update { it + amountMl }
            return 1
        }
    }
}

private class FakeExpensesToday : ExpensesToday {
    val totals = mutableMapOf<YearMonth, Money>()
    override fun observeMonthTotal(month: YearMonth): Flow<Money> = MutableStateFlow(totals[month] ?: Money.Zero)
}

private class FakeReadingToday : ReadingToday {
    val book = MutableStateFlow<BookNow?>(null)
    override fun observeReadingNow(): Flow<BookNow?> = book
    override suspend fun addPages(bookId: Long) {
        book.value = book.value?.let { it.copy(currentPage = it.currentPage + ReadingDefaults.QUICK_PAGES) }
    }
}

private class FakeBillsToday : BillsToday {
    val bills = MutableStateFlow<List<BillDue>>(emptyList())
    val paid = mutableListOf<Long>()
    override fun observeDue(until: LocalDate): Flow<List<BillDue>> = bills.map { all -> all.filter { it.dueDate <= until } }
    override suspend fun markPaid(billId: Long) {
        paid += billId
        bills.update { all -> all.filterNot { it.billId == billId } }
    }
}

private class FakePrayerToday : PrayerToday {
    override fun observeDay(date: LocalDate): Flow<PrayerDaySummary> = MutableStateFlow(
        PrayerDaySummary(
            date = date,
            cityId = "cairo",
            cityNameEn = "Cairo",
            cityNameAr = "القاهرة",
            slots = emptyList(),
            next = NextPrayerInfo(PrayerName.Dhuhr, date, LocalTime(11, 52)),
            prayedCount = 1,
            obligatoryCount = 5,
        ),
    )

    override suspend fun setPrayed(date: LocalDate, prayer: PrayerName, prayed: Boolean) = Unit
}

private class FakeRitualsToday : RitualsToday {
    val tasks = MutableStateFlow<List<DailyTaskSummary>>(emptyList())
    override fun observeTasks(date: LocalDate): Flow<List<DailyTaskSummary>> = tasks
    override fun observeUnfinishedCount(beforeDate: LocalDate): Flow<Int> = MutableStateFlow(0)
    override fun observeFocusMinutesBetween(from: LocalDate, to: LocalDate): Flow<Int> = MutableStateFlow(50)
    override fun observeHabitsSummary(from: LocalDate, to: LocalDate, today: LocalDate): Flow<List<HabitWeekSummary>> =
        MutableStateFlow(emptyList())
    override suspend fun toggleTask(id: Long, done: Boolean) {
        tasks.update { list -> list.map { if (it.id == id) it.copy(done = done) else it } }
    }
    override suspend fun addTask(title: String, date: LocalDate, anchorPrayer: String?): Long = 1L
    override suspend fun carryOverUnfinished(beforeDate: LocalDate, targetDate: LocalDate) = Unit
}
