package app.daylo.feature.bills.domain

import app.daylo.core.common.Money
import app.daylo.core.testing.TestAppClock
import app.daylo.feature.bills.domain.model.Bill
import app.daylo.feature.bills.domain.model.BillCycle
import app.daylo.feature.bills.domain.model.BillDraft
import app.daylo.feature.bills.domain.model.BillError
import app.daylo.feature.bills.domain.model.BillKind
import app.daylo.feature.bills.domain.repository.BillRepository
import app.daylo.feature.bills.domain.usecase.MarkBillPaidUseCase
import app.daylo.feature.bills.domain.usecase.SaveBillUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class SaveBillTest {
    private val repository = RecordingBills()

    @Test
    fun aBillNeedsANameAndAnAmount() = runTest {
        val errors = SaveBillUseCase(repository)(null, draft(name = "  ", amount = null))
        assertEquals(setOf(BillError.NameMissing, BillError.AmountMissing), errors)
        assertEquals(setOf(BillError.AmountMissing), SaveBillUseCase(repository)(null, draft(amount = Money.Zero)))
        assertEquals(emptyList(), repository.saved)
    }

    @Test
    fun theNameIsSavedWithoutExtraSpaces() = runTest {
        assertEquals(emptySet(), SaveBillUseCase(repository)(7, draft(name = "  Netflix ")))
        assertEquals(7L to "Netflix", repository.saved.single().let { it.first to it.second.name })
    }

    @Test
    fun markPaidUsesToday() = runTest {
        val clock = TestAppClock(LocalDateTime(2026, 12, 10, 23, 59))
        MarkBillPaidUseCase(repository, clock)(3)
        assertEquals(listOf(3L to LocalDate(2026, 12, 10)), repository.paid)
    }

    private fun draft(name: String = "Internet", amount: Money? = Money.pounds(450)) = BillDraft(
        name = name, amount = amount, kind = BillKind.Subscription, cycle = BillCycle.Monthly, everyDays = 30,
        nextDue = LocalDate(2026, 12, 15), remindDaysBefore = 1, remindAt = LocalTime(9, 0), active = true,
    )

    private class RecordingBills : BillRepository {
        val saved = mutableListOf<Pair<Long?, BillDraft>>()
        val paid = mutableListOf<Pair<Long, LocalDate>>()

        override fun observeAll(): Flow<List<Bill>> = emptyFlow()
        override suspend fun bill(id: Long): Bill? = null
        override suspend fun active(): List<Bill> = emptyList()
        override suspend fun save(id: Long?, draft: BillDraft): Long {
            saved += id to draft
            return id ?: 1
        }
        override suspend fun delete(id: Long) = Unit
        override suspend fun markPaid(id: Long, paidOn: LocalDate): Bill? {
            paid += id to paidOn
            return null
        }
    }
}
