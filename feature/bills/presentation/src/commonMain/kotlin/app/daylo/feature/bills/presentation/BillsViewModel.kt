package app.daylo.feature.bills.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.sum
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.bills.domain.rules.BillDates
import app.daylo.feature.bills.domain.usecase.MarkBillPaidUseCase
import app.daylo.feature.bills.domain.usecase.ObserveBillsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class BillsStore(
    private val observeBills: ObserveBillsUseCase,
    private val markBillPaid: MarkBillPaidUseCase,
    private val clock: AppClock,
) : BaseUdfStore<BillsState, BillsIntent, BillsEffect>(BillsState(today = clock.today())) {

    override fun onStart(scope: CoroutineScope) {
        observeBills().onEach { bills ->
            val (active, paused) = bills.partition { it.active }
            reduce {
                copy(
                    loading = false,
                    active = active.sortedBy { it.nextDue },
                    paused = paused,
                    perMonth = active.map(BillDates::perMonth).sum(),
                )
            }
        }.launchIn(scope)
    }

    override suspend fun handle(intent: BillsIntent) {
        when (intent) {
            BillsIntent.Add -> send(BillsEffect.Add)
            is BillsIntent.Open -> send(BillsEffect.Open(intent.billId))
            is BillsIntent.MarkPaid -> {
                if (intent.billId in state.value.paying) return
                reduce { copy(paying = paying + intent.billId) }
                val paid = markBillPaid(intent.billId)
                reduce { copy(paying = paying - intent.billId) }
                if (paid != null) send(BillsEffect.Paid)
            }
            BillsIntent.Refresh -> clock.today().let { if (it != state.value.today) reduce { copy(today = it) } }
        }
    }
}

class BillsViewModel(store: BillsStore) :
    UdfViewModel<BillsState, BillsIntent, BillsEffect>(store)
