package app.daylo.feature.expenses.impl

import app.daylo.core.common.Money
import app.daylo.feature.expenses.impl.domain.CategoryShare
import app.daylo.feature.expenses.impl.domain.Expense
import app.daylo.feature.expenses.impl.domain.MonthMath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth

class MonthMathTest {
    private val december = YearMonth(2026, Month.DECEMBER)

    @Test
    fun aMonthIsAddedUpByCategoryAndByDay() {
        val expenses = listOf(
            expense(1, 50, food, LocalDate(2026, 12, 1)),
            expense(2, 120, transport, LocalDate(2026, 12, 1)),
            expense(3, 80, food, LocalDate(2026, 12, 10)),
            expense(4, 30, null, LocalDate(2026, 12, 31)),
            expense(5, 999, food, LocalDate(2026, 11, 30)), // another month: left out
        )
        val summary = MonthMath.summarize(december, expenses)

        assertEquals(Money.pounds(280), summary.total)
        assertEquals(
            listOf(CategoryShare(food, Money.pounds(130)), CategoryShare(transport, Money.pounds(120)), CategoryShare(null, Money.pounds(30))),
            summary.byCategory,
        )
        assertEquals(31, summary.byDay.size)
        assertEquals(Money.pounds(170), summary.byDay[0])
        assertEquals(Money.pounds(80), summary.byDay[9])
        assertEquals(Money.pounds(30), summary.byDay[30])
        assertEquals(Money.Zero, summary.byDay[1])
        assertEquals(listOf(LocalDate(2026, 12, 31), LocalDate(2026, 12, 10), LocalDate(2026, 12, 1)), summary.days.map { it.date })
        assertEquals(Money.pounds(170), summary.days.last().total)
    }

    @Test
    fun anEmptyMonth() {
        val summary = MonthMath.summarize(YearMonth(2027, Month.FEBRUARY), emptyList())
        assertEquals(Money.Zero, summary.total)
        assertEquals(28, summary.byDay.size)
        assertEquals(emptyList(), summary.days)
    }

    @Test
    fun percentsAreRounded() {
        assertEquals(33, MonthMath.percent(Money.pounds(1), Money.pounds(3)))
        assertEquals(67, MonthMath.percent(Money.pounds(2), Money.pounds(3)))
        assertEquals(100, MonthMath.percent(Money.pounds(5), Money.pounds(5)))
        assertEquals(0, MonthMath.percent(Money.pounds(5), Money.Zero))
    }

    private fun expense(id: Long, pounds: Long, category: Long?, date: LocalDate) =
        Expense(id, Money.pounds(pounds), category, note = "", date = date, billId = null)

    private companion object {
        const val food = 1L
        const val transport = 2L
    }
}
