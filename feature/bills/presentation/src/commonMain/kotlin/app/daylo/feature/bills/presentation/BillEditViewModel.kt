package app.daylo.feature.bills.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.bills.domain.model.BillDraft
import app.daylo.feature.bills.domain.rules.BillDates
import app.daylo.feature.bills.domain.usecase.DeleteBillUseCase
import app.daylo.feature.bills.domain.usecase.GetBillUseCase
import app.daylo.feature.bills.domain.usecase.SaveBillUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Add ([billId] null) or edit a bill. */
class BillEditStore(
    private val billId: Long?,
    private val getBill: GetBillUseCase,
    private val saveBill: SaveBillUseCase,
    private val deleteBill: DeleteBillUseCase,
    clock: AppClock,
) : BaseUdfStore<BillEditState, BillEditIntent, BillEditEffect>(
    clock.today().let { BillEditState(isNew = billId == null, nextDue = it, today = it) },
) {
    override fun onStart(scope: CoroutineScope) {
        if (billId == null) reduce { copy(loading = false) } else scope.launch { load(billId) }
    }

    private suspend fun load(id: Long) {
        val bill = getBill(id)
        reduce {
            if (bill == null) {
                copy(loading = false)
            } else {
                copy(
                    loading = false,
                    formVersion = formVersion + 1,
                    name = bill.name,
                    amount = bill.amount,
                    kind = bill.kind,
                    cycle = bill.cycle,
                    everyDays = bill.everyDays,
                    nextDue = bill.nextDue,
                    remindDaysBefore = bill.remindDaysBefore,
                    remindAt = bill.remindAt,
                    active = bill.active,
                )
            }
        }
    }

    override suspend fun handle(intent: BillEditIntent) {
        when (intent) {
            is BillEditIntent.Name -> edit { copy(name = intent.text) }
            is BillEditIntent.Amount -> edit { copy(amount = intent.amount) }
            is BillEditIntent.Kind -> reduce { copy(kind = intent.kind) }
            is BillEditIntent.Cycle -> reduce { copy(cycle = intent.cycle) }
            is BillEditIntent.EveryDays -> reduce { copy(everyDays = intent.days.coerceIn(BillDates.EVERY_DAYS_RANGE)) }
            is BillEditIntent.NextDue -> reduce { copy(nextDue = intent.date) }
            is BillEditIntent.ExpandDate -> reduce { copy(dateExpanded = intent.expanded, timeExpanded = false) }
            is BillEditIntent.RemindDays -> reduce { copy(remindDaysBefore = intent.days) }
            is BillEditIntent.RemindAt -> reduce { copy(remindAt = intent.time) }
            is BillEditIntent.ExpandTime -> reduce { copy(timeExpanded = intent.expanded, dateExpanded = false) }
            is BillEditIntent.Active -> reduce { copy(active = intent.active) }
            BillEditIntent.Save -> save()
            BillEditIntent.Delete -> reduce { copy(confirmDelete = true) }
            BillEditIntent.CancelDelete -> reduce { copy(confirmDelete = false) }
            BillEditIntent.ConfirmDelete -> {
                if (billId == null) return
                deleteBill(billId)
                send(BillEditEffect.Deleted)
            }
            BillEditIntent.Back -> send(BillEditEffect.Back)
        }
    }

    /** A change that may fix a problem: once Save was tapped, the problems list follows the form. */
    private fun edit(change: BillEditState.() -> BillEditState) = reduce {
        val next = change()
        if (next.errors.isEmpty()) next else next.copy(errors = saveBill.check(next.draft()))
    }

    private suspend fun save() {
        val current = state.value
        if (current.saving || current.loading) return
        reduce { copy(saving = true) }
        val errors = saveBill(billId, current.draft())
        reduce { copy(saving = false, errors = errors) }
        if (errors.isEmpty()) send(BillEditEffect.Saved)
    }
}

class BillEditViewModel(store: BillEditStore) :
    UdfViewModel<BillEditState, BillEditIntent, BillEditEffect>(store)

private fun BillEditState.draft() = BillDraft(
    name = name,
    amount = amount,
    kind = kind,
    cycle = cycle,
    everyDays = everyDays,
    nextDue = nextDue,
    remindDaysBefore = remindDaysBefore,
    remindAt = remindAt,
    active = active,
)
