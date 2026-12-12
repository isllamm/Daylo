package app.daylo.feature.bills.domain.usecase

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.feature.bills.domain.model.Bill
import app.daylo.feature.bills.domain.model.BillDraft
import app.daylo.feature.bills.domain.model.BillError
import app.daylo.feature.bills.domain.repository.BillRepository
import kotlinx.coroutines.flow.Flow

class ObserveBillsUseCase(private val repository: BillRepository) {
    operator fun invoke(): Flow<List<Bill>> = repository.observeAll()
}

class GetBillUseCase(private val repository: BillRepository) {
    suspend operator fun invoke(id: Long): Bill? = repository.bill(id)
}

class SaveBillUseCase(private val repository: BillRepository) {
    fun check(draft: BillDraft): Set<BillError> = buildSet {
        if (draft.name.isBlank()) add(BillError.NameMissing)
        if (draft.amount == null || draft.amount.piasters <= 0) add(BillError.AmountMissing)
    }

    suspend operator fun invoke(id: Long?, draft: BillDraft): Set<BillError> {
        val errors = check(draft)
        if (errors.isNotEmpty()) return errors
        repository.save(id, draft.copy(name = draft.name.trim()))
        return emptySet()
    }
}

class DeleteBillUseCase(private val repository: BillRepository) {
    suspend operator fun invoke(id: Long) = repository.delete(id)
}

/** Mark paid: the expense is written and the bill moves to its next date. */
class MarkBillPaidUseCase(private val repository: BillRepository, private val clock: AppClock) {
    suspend operator fun invoke(billId: Long): Bill? = repository.markPaid(billId, clock.today())
}
