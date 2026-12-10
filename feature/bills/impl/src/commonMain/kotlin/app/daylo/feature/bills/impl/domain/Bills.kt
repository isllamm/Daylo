package app.daylo.feature.bills.impl.domain

import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.common.today
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.YearMonth
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.plusMonth
import kotlinx.datetime.yearMonth

enum class BillKind { Bill, Subscription }

enum class BillCycle { Weekly, Monthly, Yearly, EveryDays }

data class Bill(
    val id: Long,
    val name: String,
    val amount: Money,
    val kind: BillKind,
    val cycle: BillCycle,
    /** Only for [BillCycle.EveryDays]. */
    val everyDays: Int,
    /** The day of the month it was set up for (1..31). */
    val anchorDay: Int,
    val nextDue: LocalDate,
    val remindDaysBefore: Int,
    val remindAt: LocalTime,
    val active: Boolean,
) {
    /** The day the reminder fires for [nextDue]. */
    val remindOn: LocalDate get() = nextDue.minus(remindDaysBefore, DateTimeUnit.DAY)
}

data class BillDraft(
    val name: String,
    val amount: Money?,
    val kind: BillKind,
    val cycle: BillCycle,
    val everyDays: Int,
    val nextDue: LocalDate,
    val remindDaysBefore: Int,
    val remindAt: LocalTime,
    val active: Boolean,
)

enum class BillError { NameMissing, AmountMissing }

interface BillRepository {
    /** Active bills first, each group by next due date. */
    fun observeAll(): Flow<List<Bill>>

    suspend fun bill(id: Long): Bill?

    suspend fun active(): List<Bill>

    /** Adds ([id] null) or updates a bill. Returns its id. */
    suspend fun save(id: Long?, draft: BillDraft): Long

    suspend fun delete(id: Long)

    /**
     * In one transaction: writes the expense (dated [paidOn]) and moves the bill to its next due date.
     * Returns the paid bill as it was, or null when it no longer exists.
     */
    suspend fun markPaid(id: Long, paidOn: LocalDate): Bill?
}

object BillDates {
    /** Reminder choices: on the day, or this many days before. */
    val REMIND_DAYS = listOf(0, 1, 2, 3, 7)
    const val DEFAULT_REMIND_DAYS = 1
    val DEFAULT_REMIND_AT = LocalTime(9, 0)
    val EVERY_DAYS_RANGE = 1..365

    /** The due date after [due]. A monthly bill set up on the 31st is due on the last day of shorter months. */
    fun next(cycle: BillCycle, everyDays: Int, anchorDay: Int, due: LocalDate): LocalDate = when (cycle) {
        BillCycle.Weekly -> due.plus(7, DateTimeUnit.DAY)
        BillCycle.EveryDays -> due.plus(everyDays.coerceIn(EVERY_DAYS_RANGE), DateTimeUnit.DAY)
        BillCycle.Monthly -> due.yearMonth.plusMonth().onAnchor(anchorDay)
        BillCycle.Yearly -> YearMonth(due.year + 1, due.month).onAnchor(anchorDay)
    }

    fun next(bill: Bill): LocalDate = next(bill.cycle, bill.everyDays, bill.anchorDay, bill.nextDue)

    private fun YearMonth.onAnchor(day: Int): LocalDate = LocalDate(year, month, day.coerceIn(1, numberOfDays))

    /** What the bill costs per month on average, to add bills of different cycles together. */
    fun perMonth(bill: Bill): Money {
        val piasters = bill.amount.piasters
        val monthly = when (bill.cycle) {
            BillCycle.Monthly -> piasters
            BillCycle.Yearly -> divideRounded(piasters, 12)
            BillCycle.Weekly -> divideRounded(piasters * 52, 12)
            BillCycle.EveryDays -> divideRounded(piasters * 365, 12L * bill.everyDays.coerceIn(EVERY_DAYS_RANGE))
        }
        return Money(monthly)
    }

    private fun divideRounded(value: Long, by: Long): Long = (value + by / 2) / by

    /** Days from [today] to the due date: 0 is today, 1 tomorrow, negative is overdue. */
    fun daysLeft(today: LocalDate, due: LocalDate): Int = today.daysUntil(due)
}

@Inject
class SaveBill(private val repository: BillRepository) {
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

/** Mark paid: the expense is written and the bill moves to its next date. */
@Inject
class MarkBillPaid(private val repository: BillRepository, private val clock: AppClock) {
    suspend operator fun invoke(billId: Long): Bill? = repository.markPaid(billId, clock.today())
}
