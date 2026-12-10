package app.daylo.feature.today

import app.cash.turbine.test
import app.daylo.core.testing.FakeNotificationAccess
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runViewModelTest
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.medicine.api.PlannedDose
import app.daylo.feature.water.api.WaterDay
import app.daylo.feature.water.api.WaterToday
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class TodayViewModelTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 8, 30))
    private val medicine = FakeMedicineToday()
    private val water = FakeWaterToday()

    private fun viewModel(notifications: FakeNotificationAccess = FakeNotificationAccess()) =
        TodayViewModel(clock, medicine, water, notifications)

    @Test
    fun showsTheDateAndAMorningGreeting() = runViewModelTest {
        val state = viewModel().state.value
        assertEquals(Greeting.Morning, state.greeting)
        assertEquals(LocalDate(2026, 12, 10), state.date)
    }

    @Test
    fun refreshPicksUpTheNewDay() = runViewModelTest {
        val viewModel = viewModel()
        clock.instant = TestAppClock(LocalDateTime(2026, 12, 11, 23, 0)).instant
        viewModel.onIntent(TodayIntent.Refresh)
        assertEquals(Greeting.Night, viewModel.state.value.greeting)
        assertEquals(LocalDate(2026, 12, 11), viewModel.state.value.medicine?.date)
        assertEquals(LocalDate(2026, 12, 11), viewModel.state.value.water?.date)
    }

    @Test
    fun takeMarksTheDoseAndSaysSo() = runViewModelTest {
        val viewModel = viewModel()
        assertEquals(DoseStatus.Open, viewModel.state.value.medicine?.doses?.single()?.status)
        viewModel.effects.test {
            viewModel.onIntent(TodayIntent.TakeDose(1, LocalTime(8, 0)))
            assertEquals(TodayEffect.DoseTaken("Vitamin D"), awaitItem())
        }
        assertEquals(DoseStatus.Taken, viewModel.state.value.medicine?.doses?.single()?.status)
    }

    @Test
    fun quickWaterAddsToTheTotal() = runViewModelTest {
        val viewModel = viewModel()
        viewModel.onIntent(TodayIntent.AddWater(250))
        assertEquals(250, viewModel.state.value.water?.totalMl)
    }

    @Test
    fun showsWhenNotificationsAreOff() = runViewModelTest {
        assertTrue(viewModel(FakeNotificationAccess(allowed = false)).state.value.notificationsOff)
    }

    @Test
    fun settingsButtonSendsANavigationEffect() = runViewModelTest {
        val viewModel = viewModel()
        viewModel.effects.test {
            viewModel.onIntent(TodayIntent.OpenSettings)
            assertEquals(TodayEffect.OpenSettings, awaitItem())
        }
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
