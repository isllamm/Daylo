package app.daylo.feature.medicine.impl

import app.cash.turbine.test
import app.daylo.core.testing.FakeNotificationAccess
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runViewModelTest
import app.daylo.feature.medicine.impl.domain.AnswerDose
import app.daylo.feature.medicine.impl.domain.DoseState
import app.daylo.feature.medicine.impl.domain.Medicine
import app.daylo.feature.medicine.impl.domain.RefillAlert
import app.daylo.feature.medicine.impl.presentation.MedicineEffect
import app.daylo.feature.medicine.impl.presentation.MedicineIntent
import app.daylo.feature.medicine.impl.presentation.MedicineViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class MedicineViewModelTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 9, 0))
    private val repository = FakeMedicineRepository()
    private val noAlert = object : RefillAlert {
        override suspend fun send(medicine: Medicine) = Unit
    }

    private fun viewModel(notifications: FakeNotificationAccess = FakeNotificationAccess()) =
        MedicineViewModel(repository, AnswerDose(repository, clock, noAlert), clock, notifications)

    @Test
    fun showsTodaysDosesAndTheWeek() = runViewModelTest {
        repository.add("Vitamin D", times = listOf(LocalTime(8, 0), LocalTime(20, 0)), stock = 3, refillAt = 5)
        val state = viewModel().state.value
        assertFalse(state.loading)
        assertEquals(listOf(DoseState.Due, DoseState.Upcoming), state.doses.map { it.state })
        assertEquals(7, state.week.size)
        assertEquals(LocalDate(2026, 12, 10), state.week.single { it.isToday }.date)
        assertTrue(state.medicines.single().needsRefill)
    }

    @Test
    fun takeMarksTheDoseAndSaysSo() = runViewModelTest {
        val vitamin = repository.add("Vitamin D")
        val viewModel = viewModel()
        viewModel.effects.test {
            viewModel.onIntent(MedicineIntent.Take(vitamin.id, LocalTime(8, 0)))
            assertEquals(MedicineEffect.Taken("Vitamin D"), awaitItem())
        }
        assertEquals(DoseState.Taken, viewModel.state.value.doses.single().state)

        viewModel.onIntent(MedicineIntent.Undo(vitamin.id, LocalTime(8, 0)))
        assertEquals(DoseState.Due, viewModel.state.value.doses.single().state)
    }

    @Test
    fun showsWhenNotificationsAreOff() = runViewModelTest {
        val notifications = FakeNotificationAccess(allowed = false)
        val viewModel = viewModel(notifications)
        assertTrue(viewModel.state.value.notificationsOff)
        viewModel.onIntent(MedicineIntent.TurnOnNotifications)
        assertFalse(viewModel.state.value.notificationsOff)
        assertEquals(1, notifications.requests)
    }
}
