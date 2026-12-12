package app.daylo.feature.bills.presentation

import app.daylo.core.common.Money
import app.daylo.feature.bills.domain.model.Bill
import app.daylo.feature.bills.domain.model.BillCycle
import app.daylo.feature.bills.domain.model.BillError
import app.daylo.feature.bills.domain.model.BillKind
import app.daylo.feature.bills.domain.rules.BillDates
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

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
