package app.daylo.feature.bills.impl.presentation

import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.common.today
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.bills.impl.domain.BillCycle
import app.daylo.feature.bills.impl.domain.BillDates
import app.daylo.feature.bills.impl.domain.BillDraft
import app.daylo.feature.bills.impl.domain.BillError
import app.daylo.feature.bills.impl.domain.BillKind
import app.daylo.feature.bills.impl.domain.BillRepository
import app.daylo.feature.bills.impl.domain.SaveBill
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

data class BillEditState(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    /** Changes when a saved bill finishes loading, so the text boxes start with its text. */
    val formVersion: Int = 0,
    val name: String = "",
    val amount: Money? = null,
    val kind: BillKind = BillKind.Bill,
    val cycle: BillCycle = BillCycle.Monthly,
    val everyDays: Int = 30,
    val nextDue: LocalDate,
    val today: LocalDate,
    val dateExpanded: Boolean = false,
    val remindDaysBefore: Int = BillDates.DEFAULT_REMIND_DAYS,
    val remindAt: LocalTime = BillDates.DEFAULT_REMIND_AT,
    val timeExpanded: Boolean = false,
    val active: Boolean = true,
    /** Shown only after the first Save tap. */
    val errors: Set<BillError> = emptySet(),
    val saving: Boolean = false,
    val confirmDelete: Boolean = false,
)

sealed interface BillEditIntent {
    data class Name(val text: String) : BillEditIntent
    data class Amount(val amount: Money?) : BillEditIntent
    data class Kind(val kind: BillKind) : BillEditIntent
    data class Cycle(val cycle: BillCycle) : BillEditIntent
    data class EveryDays(val days: Int) : BillEditIntent
    data class NextDue(val date: LocalDate) : BillEditIntent
    data class ExpandDate(val expanded: Boolean) : BillEditIntent
    data class RemindDays(val days: Int) : BillEditIntent
    data class RemindAt(val time: LocalTime) : BillEditIntent
    data class ExpandTime(val expanded: Boolean) : BillEditIntent
    data class Active(val active: Boolean) : BillEditIntent
    data object Save : BillEditIntent
    data object Delete : BillEditIntent
    data object ConfirmDelete : BillEditIntent
    data object CancelDelete : BillEditIntent
    data object Back : BillEditIntent
}

sealed interface BillEditEffect {
    data object Saved : BillEditEffect
    data object Deleted : BillEditEffect
    data object Back : BillEditEffect
}

/** Add ([billId] null) or edit a bill. */
@AssistedInject
class BillEditViewModel(
    @Assisted private val billId: Long?,
    private val repository: BillRepository,
    private val saveBill: SaveBill,
    clock: AppClock,
) : MviViewModel<BillEditState, BillEditIntent, BillEditEffect>(
    clock.today().let { BillEditState(isNew = billId == null, nextDue = it, today = it) },
) {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class, binding = binding<ManualViewModelAssistedFactory>())
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(billId: Long?): BillEditViewModel
    }

    init {
        if (billId == null) reduce { copy(loading = false) } else viewModelScope.launch { load(billId) }
    }

    private suspend fun load(id: Long) {
        val bill = repository.bill(id)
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
                repository.delete(billId)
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
