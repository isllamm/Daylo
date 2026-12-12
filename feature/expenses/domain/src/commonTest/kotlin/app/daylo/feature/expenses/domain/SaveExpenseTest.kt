package app.daylo.feature.expenses.domain

import app.daylo.core.common.Money
import app.daylo.feature.expenses.domain.model.Category
import app.daylo.feature.expenses.domain.model.Expense
import app.daylo.feature.expenses.domain.model.ExpenseDraft
import app.daylo.feature.expenses.domain.model.ExpenseError
import app.daylo.feature.expenses.domain.repository.ExpenseRepository
import app.daylo.feature.expenses.domain.usecase.AddCategoryUseCase
import app.daylo.feature.expenses.domain.usecase.SaveExpenseUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

class SaveExpenseTest {
    private val repository = RecordingExpenses()
    private val today = LocalDate(2026, 12, 10)

    @Test
    fun anExpenseNeedsAnAmountAndACategory() = runTest {
        val save = SaveExpenseUseCase(repository)
        assertEquals(setOf(ExpenseError.AmountMissing, ExpenseError.CategoryMissing), save(null, ExpenseDraft(null, null, "", today)))
        assertEquals(setOf(ExpenseError.AmountMissing), save(null, ExpenseDraft(Money.Zero, 1, "", today)))
        assertEquals(emptyList(), repository.saved)
    }

    @Test
    fun theNoteIsSavedWithoutExtraSpaces() = runTest {
        assertEquals(emptySet(), SaveExpenseUseCase(repository)(null, ExpenseDraft(Money(1_250), 2, "  coffee  ", today)))
        assertEquals(listOf("coffee"), repository.saved)
    }

    @Test
    fun aNewCategoryNeedsAFreshName() = runTest {
        val add = AddCategoryUseCase(repository)
        val existing = listOf(Category(1, null, "Gym", 0xFF2ED47A))
        assertNull(add("  ", 0xFF2ED47A, existing, setOf("Food")))
        assertNull(add("gym", 0xFF2ED47A, existing, setOf("Food")))
        assertNull(add(" FOOD ", 0xFF2ED47A, existing, setOf("Food")))
        assertEquals(10, add(" Books ", 0xFF2ED47A, existing, setOf("Food")))
        assertEquals(listOf("Books"), repository.categories)
    }

    private class RecordingExpenses : ExpenseRepository {
        val saved = mutableListOf<String>()
        val categories = mutableListOf<String>()

        override fun observeCategories(): Flow<List<Category>> = emptyFlow()
        override fun observeMonth(month: YearMonth): Flow<List<Expense>> = emptyFlow()
        override fun observeTotal(month: YearMonth): Flow<Money> = emptyFlow()
        override suspend fun expense(id: Long): Expense? = null
        override suspend fun lastCategoryId(): Long? = null
        override suspend fun save(id: Long?, amount: Money, categoryId: Long, note: String, date: LocalDate, receipt: String?): Long {
            saved += note
            return 1
        }
        override suspend fun delete(id: Long) = Unit
        override suspend fun addCategory(name: String, colorArgb: Long): Long {
            categories += name
            return 10
        }
        override suspend fun addBillPayment(billId: Long, amount: Money, note: String, date: LocalDate): Long = 1
    }
}
