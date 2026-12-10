package app.daylo.feature.bills.impl

import app.daylo.core.common.Money
import app.daylo.feature.bills.impl.domain.Bill
import app.daylo.feature.bills.impl.domain.BillCycle
import app.daylo.feature.bills.impl.domain.BillDates
import app.daylo.feature.bills.impl.domain.BillKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class BillDatesTest {
    @Test
    fun aBillSetUpOnThe31stComesOnTheLastDayOfShortMonths() {
        val dates = generateSequence(LocalDate(2027, 1, 31)) { BillDates.next(BillCycle.Monthly, 0, anchorDay = 31, due = it) }
            .take(4).toList()
        assertEquals(listOf(LocalDate(2027, 1, 31), LocalDate(2027, 2, 28), LocalDate(2027, 3, 31), LocalDate(2027, 4, 30)), dates)
    }

    @Test
    fun aMonthlyBillMovesIntoTheNextYear() {
        assertEquals(LocalDate(2027, 1, 15), BillDates.next(BillCycle.Monthly, 0, anchorDay = 15, due = LocalDate(2026, 12, 15)))
    }

    @Test
    fun aYearlyBillOnFebruary29KeepsItsDayInLeapYears() {
        val dates = generateSequence(LocalDate(2028, 2, 29)) { BillDates.next(BillCycle.Yearly, 0, anchorDay = 29, due = it) }
            .take(5).toList()
        assertEquals(
            listOf(LocalDate(2028, 2, 29), LocalDate(2029, 2, 28), LocalDate(2030, 2, 28), LocalDate(2031, 2, 28), LocalDate(2032, 2, 29)),
            dates,
        )
    }

    @Test
    fun weeklyAndEveryFewDays() {
        assertEquals(LocalDate(2027, 1, 3), BillDates.next(BillCycle.Weekly, 0, 27, LocalDate(2026, 12, 27)))
        assertEquals(LocalDate(2027, 1, 6), BillDates.next(BillCycle.EveryDays, 10, 27, LocalDate(2026, 12, 27)))
        // A broken day count never makes the bill stay on the same day.
        assertEquals(LocalDate(2026, 12, 28), BillDates.next(BillCycle.EveryDays, 0, 27, LocalDate(2026, 12, 27)))
    }

    @Test
    fun everyCycleIsTurnedIntoAMonthlyCost() {
        assertEquals(Money.pounds(120), BillDates.perMonth(bill(Money.pounds(120), BillCycle.Monthly)))
        assertEquals(Money.pounds(100), BillDates.perMonth(bill(Money.pounds(1_200), BillCycle.Yearly)))
        // 52 weeks over 12 months: 100 × 52 ÷ 12 = 433.33
        assertEquals(Money(43_333), BillDates.perMonth(bill(Money.pounds(100), BillCycle.Weekly)))
        // Every 30 days: 300 × 365 ÷ 360 = 304.17
        assertEquals(Money(30_417), BillDates.perMonth(bill(Money.pounds(300), BillCycle.EveryDays, everyDays = 30)))
    }

    @Test
    fun theReminderDayAndDaysLeft() {
        val bill = bill(Money.pounds(50), BillCycle.Monthly).copy(nextDue = LocalDate(2027, 1, 1), remindDaysBefore = 2)
        assertEquals(LocalDate(2026, 12, 30), bill.remindOn)
        assertEquals(0, BillDates.daysLeft(LocalDate(2027, 1, 1), bill.nextDue))
        assertEquals(1, BillDates.daysLeft(LocalDate(2026, 12, 31), bill.nextDue))
        assertEquals(-3, BillDates.daysLeft(LocalDate(2027, 1, 4), bill.nextDue))
    }

    private fun bill(amount: Money, cycle: BillCycle, everyDays: Int = 0) = Bill(
        id = 1, name = "Internet", amount = amount, kind = BillKind.Bill, cycle = cycle, everyDays = everyDays,
        anchorDay = 1, nextDue = LocalDate(2027, 1, 1), remindDaysBefore = 1, remindAt = LocalTime(9, 0), active = true,
    )
}
