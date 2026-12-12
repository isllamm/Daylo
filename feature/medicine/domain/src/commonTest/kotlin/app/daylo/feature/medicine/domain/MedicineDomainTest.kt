package app.daylo.feature.medicine.domain

import app.daylo.core.testing.TestAppClock
import app.daylo.feature.medicine.domain.model.DoseAnswer
import app.daylo.feature.medicine.domain.model.DoseState
import app.daylo.feature.medicine.domain.model.Medicine
import app.daylo.feature.medicine.domain.model.MedicineDraft
import app.daylo.feature.medicine.domain.model.MedicineError
import app.daylo.feature.medicine.domain.repository.RefillAlert
import app.daylo.feature.medicine.domain.rules.DoseCalendar
import app.daylo.feature.medicine.domain.usecase.AnswerDoseUseCase
import app.daylo.feature.medicine.domain.usecase.SaveMedicineUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class MedicineDomainTest {
    private val today = LocalDate(2026, 12, 10) // a Thursday
    private val clock = TestAppClock(LocalDateTime(today, LocalTime(9, 0)))
    private val repository = FakeMedicineRepository()
    private val alerts = mutableListOf<String>()
    private val refillAlert = object : RefillAlert {
        override suspend fun send(medicine: Medicine) {
            alerts += medicine.name
        }
    }
    private val answerDose = AnswerDoseUseCase(repository, clock, refillAlert)

    @Test
    fun theWeekStartsOnSunday() {
        val week = DoseCalendar.weekOf(today)
        assertEquals(LocalDate(2026, 12, 6), week.first())
        assertEquals(DayOfWeek.SUNDAY, week.first().dayOfWeek)
        assertEquals(LocalDate(2026, 12, 12), week.last())
    }

    @Test
    fun doseStatesFollowTheClock() = runTest {
        val vitamin = repository.add("Vitamin D", times = listOf(LocalTime(8, 0), LocalTime(20, 0)))
        val now = LocalDateTime(today, LocalTime(9, 0))
        val todaySlots = DoseCalendar.slotsOn(today, listOf(vitamin), emptyList(), now)
        assertEquals(listOf(DoseState.Due, DoseState.Upcoming), todaySlots.map { it.state })
        val yesterday = DoseCalendar.slotsOn(LocalDate(2026, 12, 9), listOf(vitamin), emptyList(), now)
        assertEquals(listOf(DoseState.Missed, DoseState.Missed), yesterday.map { it.state })
    }

    @Test
    fun noDosesBeforeTheStartDayOrOnOffDays() {
        val medicine = Medicine(1, "Iron", "", listOf(LocalTime(8, 0)), setOf(DayOfWeek.MONDAY), 1, null, 0, today, null)
        assertTrue(medicine.timesOn(LocalDate(2026, 12, 7)).isEmpty()) // a Monday before the start
        assertTrue(medicine.timesOn(today).isEmpty()) // Thursday
        assertEquals(listOf(LocalTime(8, 0)), medicine.timesOn(LocalDate(2026, 12, 14)))
    }

    @Test
    fun takingUsesStockAndUndoGivesItBack() = runTest {
        val vitamin = repository.add("Vitamin D", stock = 10, perDose = 2)
        answerDose(vitamin.id, today, LocalTime(8, 0), DoseAnswer.Taken)
        assertEquals(8, repository.medicine(vitamin.id)?.stock)
        answerDose(vitamin.id, today, LocalTime(8, 0), DoseAnswer.Taken) // twice is still one dose
        assertEquals(8, repository.medicine(vitamin.id)?.stock)
        answerDose(vitamin.id, today, LocalTime(8, 0), null)
        assertEquals(10, repository.medicine(vitamin.id)?.stock)
        answerDose(vitamin.id, today, LocalTime(8, 0), DoseAnswer.Skipped)
        assertEquals(10, repository.medicine(vitamin.id)?.stock)
    }

    @Test
    fun theRefillAlertGoesOutOnceWhenStockReachesTheLevel() = runTest {
        val vitamin = repository.add("Vitamin D", times = listOf(LocalTime(8, 0), LocalTime(20, 0)), stock = 6, refillAt = 5)
        answerDose(vitamin.id, today, LocalTime(8, 0), DoseAnswer.Taken) // 6 -> 5
        assertEquals(listOf("Vitamin D"), alerts)
        answerDose(vitamin.id, today, LocalTime(20, 0), DoseAnswer.Taken) // 5 -> 4: already below, no second alert
        assertEquals(listOf("Vitamin D"), alerts)
    }

    @Test
    fun saveChecksTheForm() = runTest {
        val save = SaveMedicineUseCase(repository, clock)
        val empty = MedicineDraft("  ", "", emptyList(), emptySet(), 1, null, 5)
        assertEquals(
            setOf(MedicineError.NameMissing, MedicineError.NoTimes, MedicineError.NoDays, MedicineError.StockMissing),
            save(null, empty, trackStock = true),
        )
        assertTrue(repository.medicines().isEmpty())

        val good = MedicineDraft(" Vitamin D ", "1 tablet", listOf(LocalTime(20, 0), LocalTime(8, 0), LocalTime(8, 0)), setOf(DayOfWeek.MONDAY), 1, 30, 5)
        assertTrue(save(null, good, trackStock = false).isEmpty())
        val saved = repository.medicines().single()
        assertEquals("Vitamin D", saved.name)
        assertEquals(listOf(LocalTime(8, 0), LocalTime(20, 0)), saved.times)
        assertEquals(null, saved.stock) // stock tracking was off
        assertEquals(today, saved.startDate)
    }
}
