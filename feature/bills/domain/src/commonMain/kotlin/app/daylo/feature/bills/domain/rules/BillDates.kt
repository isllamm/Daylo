package app.daylo.feature.bills.domain.rules

import app.daylo.core.common.Money
import app.daylo.feature.bills.domain.model.Bill
import app.daylo.feature.bills.domain.model.BillCycle
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.YearMonth
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.plusMonth
import kotlinx.datetime.yearMonth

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
