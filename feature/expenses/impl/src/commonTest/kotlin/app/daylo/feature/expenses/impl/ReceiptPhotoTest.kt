package app.daylo.feature.expenses.impl

import app.daylo.core.common.Money
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runViewModelTest
import app.daylo.feature.expenses.impl.domain.AddCategory
import app.daylo.feature.expenses.impl.domain.Category
import app.daylo.feature.expenses.impl.domain.Expense
import app.daylo.feature.expenses.impl.domain.ExpenseRepository
import app.daylo.feature.expenses.impl.domain.ReceiptPhotos
import app.daylo.feature.expenses.impl.domain.SaveExpense
import app.daylo.feature.expenses.impl.presentation.ExpenseEditIntent
import app.daylo.feature.expenses.impl.presentation.ExpenseEditViewModel
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth

class ReceiptPhotoTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 9, 0))
    private val photos = MemoryPhotos()
    private val repository = MemoryExpenses()

    private fun viewModel(id: Long?) =
        ExpenseEditViewModel(id, repository, SaveExpense(repository), AddCategory(repository), photos, clock)

    @Test
    fun aNewPhotoIsWrittenOnlyWhenSaved() = runViewModelTest {
        val viewModel = viewModel(null)
        photos.next = byteArrayOf(1, 2, 3)
        viewModel.onIntent(ExpenseEditIntent.AddPhoto(fromCamera = true))
        assertContentEquals(byteArrayOf(1, 2, 3), viewModel.state.value.photo)
        assertTrue(photos.files.isEmpty(), "leaving now leaves no file behind")

        viewModel.onIntent(ExpenseEditIntent.Amount(Money(5_000)))
        viewModel.onIntent(ExpenseEditIntent.PickCategory(1))
        viewModel.onIntent(ExpenseEditIntent.Save)
        val saved = repository.rows.values.single()
        assertEquals(setOf(saved.receipt), photos.files.keys)
    }

    @Test
    fun replacingOrRemovingDeletesTheOldFile() = runViewModelTest {
        val old = photos.save(byteArrayOf(9))
        repository.rows[7] = Expense(7, Money(100), 1, "", LocalDate(2026, 12, 1), billId = null, receipt = old)

        val viewModel = viewModel(7)
        assertContentEquals(byteArrayOf(9), viewModel.state.value.photo)
        photos.next = byteArrayOf(4)
        viewModel.onIntent(ExpenseEditIntent.AddPhoto(fromCamera = false))
        viewModel.onIntent(ExpenseEditIntent.Save)
        val replaced = repository.rows.getValue(7).receipt
        assertEquals(setOf(replaced), photos.files.keys, "the old photo is gone")

        val again = viewModel(7)
        again.onIntent(ExpenseEditIntent.RemovePhoto)
        again.onIntent(ExpenseEditIntent.Save)
        assertNull(repository.rows.getValue(7).receipt)
        assertTrue(photos.files.isEmpty())
    }

    @Test
    fun aPhotoFromAnotherPhoneShowsAsMissing() = runViewModelTest {
        repository.rows[3] = Expense(3, Money(100), 1, "", LocalDate(2026, 12, 1), billId = null, receipt = "elsewhere.jpg")
        val viewModel = viewModel(3)
        assertTrue(viewModel.state.value.photoMissing)
        // Saving without touching it keeps the name.
        viewModel.onIntent(ExpenseEditIntent.Save)
        assertEquals("elsewhere.jpg", repository.rows.getValue(3).receipt)
    }

    private class MemoryPhotos : ReceiptPhotos {
        val files = mutableMapOf<String, ByteArray>()
        var next: ByteArray? = null
        private var count = 0

        override suspend fun take(fromCamera: Boolean): ByteArray? = next
        override suspend fun save(photo: ByteArray): String = "photo-${++count}.jpg".also { files[it] = photo }
        override suspend fun load(name: String): ByteArray? = files[name]
        override suspend fun delete(name: String) {
            files.remove(name)
        }
    }

    private class MemoryExpenses : ExpenseRepository {
        val rows = mutableMapOf<Long, Expense>()

        override fun observeCategories(): Flow<List<Category>> = flowOf(listOf(Category(1, "food", "Food", 0xFFFF8A1F)))
        override fun observeMonth(month: YearMonth): Flow<List<Expense>> = emptyFlow()
        override fun observeTotal(month: YearMonth): Flow<Money> = emptyFlow()
        override suspend fun expense(id: Long): Expense? = rows[id]
        override suspend fun lastCategoryId(): Long? = null
        override suspend fun save(id: Long?, amount: Money, categoryId: Long, note: String, date: LocalDate, receipt: String?): Long {
            val key = id ?: ((rows.keys.maxOrNull() ?: 0) + 1)
            rows[key] = Expense(key, amount, categoryId, note, date, billId = null, receipt = receipt)
            return key
        }
        override suspend fun delete(id: Long) {
            rows.remove(id)
        }
        override suspend fun addCategory(name: String, colorArgb: Long): Long = 2
        override suspend fun addBillPayment(billId: Long, amount: Money, note: String, date: LocalDate): Long = 0
    }
}
