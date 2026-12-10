package app.daylo.feature.bills.impl.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.common.sum
import app.daylo.core.common.today
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.bills.impl.domain.Bill
import app.daylo.feature.bills.impl.domain.BillDates
import app.daylo.feature.bills.impl.domain.BillRepository
import app.daylo.feature.bills.impl.domain.MarkBillPaid
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

data class BillsState(
    val loading: Boolean = true,
    val today: LocalDate,
    val active: List<Bill> = emptyList(),
    val paused: List<Bill> = emptyList(),
    /** Every active bill as a monthly cost, added up. */
    val perMonth: Money = Money.Zero,
    /** A Mark paid tap is being saved; its button waits. */
    val paying: Set<Long> = emptySet(),
)

sealed interface BillsIntent {
    data object Add : BillsIntent
    data class Open(val billId: Long) : BillsIntent
    data class MarkPaid(val billId: Long) : BillsIntent
    data object Refresh : BillsIntent
}

sealed interface BillsEffect {
    data object Add : BillsEffect
    data class Open(val billId: Long) : BillsEffect
    data object Paid : BillsEffect
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class BillsViewModel(
    repository: BillRepository,
    private val markBillPaid: MarkBillPaid,
    private val clock: AppClock,
) : MviViewModel<BillsState, BillsIntent, BillsEffect>(BillsState(today = clock.today())) {

    init {
        repository.observeAll().onEach { bills ->
            val (active, paused) = bills.partition { it.active }
            reduce {
                copy(
                    loading = false,
                    active = active.sortedBy { it.nextDue },
                    paused = paused,
                    perMonth = active.map(BillDates::perMonth).sum(),
                )
            }
        }.launchIn(viewModelScope)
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
