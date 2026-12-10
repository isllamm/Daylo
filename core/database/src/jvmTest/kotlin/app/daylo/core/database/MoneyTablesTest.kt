package app.daylo.core.database

import androidx.room3.Room
import app.daylo.core.database.bill.BillEntity
import app.daylo.core.database.category.CategoryEntity
import app.daylo.core.database.expense.ExpenseEntity
import app.daylo.core.database.savings.SavingsEntryEntity
import app.daylo.core.database.savings.SavingsGoalEntity
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class MoneyTablesTest {
    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>().buildDayloDatabase(Dispatchers.IO)
    private val expenses = database.expenseDao()
    private val bills = database.billDao()
    private val savings = database.savingsDao()

    @AfterTest
    fun close() = database.close()

    @Test
    fun monthTotalsCountOnlyDaysInTheMonth() = runTest {
        listOf(20_423L to 1_000L, 20_424L to 250L, 20_453L to 75L, 20_454L to 999L).forEach { (day, piasters) ->
            expenses.insert(ExpenseEntity(amountPiasters = piasters, categoryId = null, note = "", date = day, billId = null, createdAt = day))
        }
        assertEquals(325L, expenses.observeTotalBetween(20_424, 20_453).first())
        assertEquals(listOf(20_453L, 20_424L), expenses.observeBetween(20_424, 20_453).first().map { it.date })
        assertEquals(0L, expenses.observeTotalBetween(30_000, 30_030).first())
    }

    @Test
    fun deletingACategoryOrABillKeepsTheExpense() = runTest {
        val category = database.categoryDao().insert(CategoryEntity(key = null, name = "Gym", icon = "custom", colorArgb = 0, sortOrder = 9))
        val bill = bills.insert(
            BillEntity(
                name = "Gym", amountPiasters = 60_000, kind = "subscription", cycle = "monthly", everyDays = 30, anchorDay = 1,
                nextDue = 20_454, remindDaysBefore = 1, remindMinute = 540, active = true, createdAt = 0,
            ),
        )
        val id = expenses.insert(ExpenseEntity(amountPiasters = 60_000, categoryId = category, note = "Gym", date = 20_424, billId = bill, createdAt = 1))

        bills.delete(bill)
        // The app has no "delete category" yet; clearing the table checks the same rule.
        database.backupDao().clearCategories()

        val left = expenses.byId(id)!!
        assertNull(left.billId)
        assertNull(left.categoryId)
        assertEquals(60_000L, left.amountPiasters)
    }

    @Test
    fun deletingAGoalDeletesItsHistory() = runTest {
        val goal = savings.insertGoal(SavingsGoalEntity(name = "Trip", targetPiasters = 100_000, deadline = null, createdAt = 0))
        val other = savings.insertGoal(SavingsGoalEntity(name = "Phone", targetPiasters = 200_000, deadline = null, createdAt = 1))
        savings.insertEntry(SavingsEntryEntity(goalId = goal, amountPiasters = 30_000, at = 1, note = ""))
        savings.insertEntry(SavingsEntryEntity(goalId = goal, amountPiasters = -5_000, at = 2, note = ""))
        savings.insertEntry(SavingsEntryEntity(goalId = other, amountPiasters = 1_000, at = 3, note = ""))
        assertEquals(25_000L, savings.total(goal))

        savings.deleteGoal(goal)

        assertEquals(0L, savings.total(goal))
        assertEquals(listOf(other to 1_000L), savings.observeTotals().first().map { it.goalId to it.total })
    }
}
