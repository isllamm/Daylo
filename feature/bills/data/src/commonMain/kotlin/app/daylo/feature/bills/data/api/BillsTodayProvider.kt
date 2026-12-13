package app.daylo.feature.bills.data.api

import app.daylo.core.common.Money
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.bills.api.BillsAssistantApi
import app.daylo.feature.bills.api.BillsToday
import app.daylo.feature.bills.domain.model.BillCycle
import app.daylo.feature.bills.domain.repository.BillRepository
import app.daylo.feature.bills.domain.usecase.MarkBillPaidUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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

class BillsAssistantApiImpl(
    private val repository: BillRepository,
    private val markBillPaid: MarkBillPaidUseCase,
) : BillsAssistantApi {
    override suspend fun listActiveBills(): List<BillDue> = repository.observeAll().first()
        .filter { it.active }
        .sortedBy { it.nextDue }
        .map { BillDue(it.id, it.name, it.amount, it.nextDue) }

    override suspend fun estimatedMonthlyTotal(): Money {
        val sum = repository.observeAll().first()
            .filter { it.active }
            .sumOf { bill ->
                val piasters = bill.amount.piasters
                when (bill.cycle) {
                    BillCycle.Monthly -> piasters
                    BillCycle.Weekly -> piasters * 52L / 12L
                    BillCycle.Yearly -> piasters / 12L
                    BillCycle.EveryDays -> if (bill.everyDays > 0) piasters * 30L / bill.everyDays else piasters
                }
            }
        return Money(sum)
    }

    override suspend fun markPaid(billId: Long) {
        markBillPaid(billId)
    }
}
