package app.daylo.feature.bills.data.api

import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.bills.api.BillsToday
import app.daylo.feature.bills.domain.repository.BillRepository
import app.daylo.feature.bills.domain.usecase.MarkBillPaidUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

class BillsTodayProvider(
    private val repository: BillRepository,
    private val markBillPaid: MarkBillPaidUseCase,
) : BillsToday {
    override fun observeDue(until: LocalDate): Flow<List<BillDue>> = repository.observeAll().map { bills ->
        bills.filter { it.active && it.nextDue <= until }
            .sortedBy { it.nextDue }
            .map { BillDue(it.id, it.name, it.amount, it.nextDue) }
    }

    override suspend fun markPaid(billId: Long) {
        markBillPaid(billId)
    }
}
