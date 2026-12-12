package app.daylo.feature.bills.domain.model

import app.daylo.core.common.Money
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus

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
