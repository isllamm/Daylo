package app.daylo.feature.expenses.presentation

import app.cash.turbine.test
import app.daylo.core.common.Money
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.assistant.api.ReceiptScanCategory
import app.daylo.feature.assistant.api.ReceiptScanData
import app.daylo.feature.assistant.api.ReceiptScanResult
import app.daylo.feature.assistant.api.ReceiptScanner
import app.daylo.feature.expenses.domain.model.Category
import app.daylo.feature.expenses.domain.model.Expense
import app.daylo.feature.expenses.domain.repository.ExpenseRepository
import app.daylo.feature.expenses.domain.repository.ReceiptPhotos
import app.daylo.feature.expenses.domain.usecase.AddCategoryUseCase
import app.daylo.feature.expenses.domain.usecase.DeleteExpenseUseCase
import app.daylo.feature.expenses.domain.usecase.DeleteReceiptPhotoUseCase
import app.daylo.feature.expenses.domain.usecase.GetExpenseUseCase
import app.daylo.feature.expenses.domain.usecase.GetLastExpenseCategoryUseCase
import app.daylo.feature.expenses.domain.usecase.LoadReceiptPhotoUseCase
import app.daylo.feature.expenses.domain.usecase.ObserveCategoriesUseCase
import app.daylo.feature.expenses.domain.usecase.ObserveReceiptScanReadyUseCase
import app.daylo.feature.expenses.domain.usecase.SaveExpenseUseCase
import app.daylo.feature.expenses.domain.usecase.SaveReceiptPhotoUseCase
import app.daylo.feature.expenses.domain.usecase.ScanReceiptUseCase
import app.daylo.feature.expenses.domain.usecase.TakeReceiptPhotoUseCase
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth

class ReceiptPhotoStoreTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 9, 0))
    private val photos = MemoryPhotos()
    private val repository = MemoryExpenses()
    private val scanner = FakeScanner()

    private fun createStore(id: Long?, scope: CoroutineScope) = ExpenseEditStore(
        expenseId = id,
        observeCategories = ObserveCategoriesUseCase(repository),
        getLastCategoryId = GetLastExpenseCategoryUseCase(repository),
        getExpense = GetExpenseUseCase(repository),
        saveExpense = SaveExpenseUseCase(repository),
        deleteExpense = DeleteExpenseUseCase(repository),
        addCategory = AddCategoryUseCase(repository),
        takePhoto = TakeReceiptPhotoUseCase(photos),
        savePhoto = SaveReceiptPhotoUseCase(photos),
        loadPhoto = LoadReceiptPhotoUseCase(photos),
        deletePhoto = DeleteReceiptPhotoUseCase(photos),
        observeReceiptScanReady = ObserveReceiptScanReadyUseCase(scanner),
        scanReceipt = ScanReceiptUseCase(scanner),
        clock = clock,
    ).apply { attach(scope) }

    @Test
    fun aNewPhotoIsWrittenOnlyWhenSaved() = runStoreTest {
        val store = createStore(null, backgroundScope)
        photos.next = byteArrayOf(1, 2, 3)
        store.onIntent(ExpenseEditIntent.AddPhoto(fromCamera = true))
        assertContentEquals(byteArrayOf(1, 2, 3), store.state.value.photo)
        assertTrue(photos.files.isEmpty(), "leaving now leaves no file behind")

        store.onIntent(ExpenseEditIntent.Amount(Money(5_000)))
        store.onIntent(ExpenseEditIntent.PickCategory(1))
        store.onIntent(ExpenseEditIntent.Save)
        val saved = repository.rows.values.single()
        assertEquals(setOf(saved.receipt), photos.files.keys)
    }

    @Test
    fun replacingOrRemovingDeletesTheOldFile() = runStoreTest {
        val old = photos.save(byteArrayOf(9))
        repository.rows[7] = Expense(7, Money(100), 1, "", LocalDate(2026, 12, 1), billId = null, receipt = old)

        val store = createStore(7, backgroundScope)
        assertContentEquals(byteArrayOf(9), store.state.value.photo)
        photos.next = byteArrayOf(4)
        store.onIntent(ExpenseEditIntent.AddPhoto(fromCamera = false))
        store.onIntent(ExpenseEditIntent.Save)
        val replaced = repository.rows.getValue(7).receipt
        assertEquals(setOf(replaced), photos.files.keys, "the old photo is gone")

        val again = createStore(7, backgroundScope)
        again.onIntent(ExpenseEditIntent.RemovePhoto)
        again.onIntent(ExpenseEditIntent.Save)
        assertNull(repository.rows.getValue(7).receipt)
        assertTrue(photos.files.isEmpty())
    }

    @Test
    fun aPhotoFromAnotherPhoneShowsAsMissing() = runStoreTest {
        repository.rows[3] = Expense(3, Money(100), 1, "", LocalDate(2026, 12, 1), billId = null, receipt = "elsewhere.jpg")
        val store = createStore(3, backgroundScope)
        assertTrue(store.state.value.photoMissing)
        store.onIntent(ExpenseEditIntent.Save)
        assertEquals("elsewhere.jpg", repository.rows.getValue(3).receipt)
    }

    @Test
    fun scanningAReceiptFillsAmountNoteCategoryAndDate() = runStoreTest {
        scanner.ready.value = true
        scanner.nextResult = ReceiptScanResult.Success(
            ReceiptScanData(
                amount = Money(14_550),
                date = LocalDate(2026, 12, 8),
                note = "Grocery Store",
                suggestedCategoryId = 1L,
                merchant = "Carrefour",
            ),
        )
        val store = createStore(null, backgroundScope)
        assertTrue(store.state.value.aiReady)
        photos.next = byteArrayOf(5, 6, 7)
        store.onIntent(ExpenseEditIntent.AddPhoto(fromCamera = false))

        store.effects.test {
            store.onIntent(ExpenseEditIntent.ScanReceipt("en"))
            assertEquals(ExpenseEditEffect.ReceiptScanned, awaitItem())
        }
        assertEquals(Money(14_550), store.state.value.amount)
        assertEquals(LocalDate(2026, 12, 8), store.state.value.date)
        assertEquals("Grocery Store", store.state.value.note)
        assertEquals(1L, store.state.value.categoryId)
        assertTrue(store.state.value.formVersion > 0)
    }

    @Test
    fun scanningRateLimitedSendsRateLimitedEffect() = runStoreTest {
        scanner.ready.value = true
        scanner.nextResult = ReceiptScanResult.RateLimited(30)
        val store = createStore(null, backgroundScope)
        photos.next = byteArrayOf(5, 6, 7)
        store.onIntent(ExpenseEditIntent.AddPhoto(fromCamera = true))

        store.effects.test {
            store.onIntent(ExpenseEditIntent.ScanReceipt("en"))
            assertEquals(ExpenseEditEffect.ScanRateLimited, awaitItem())
        }
    }

    private class FakeScanner : ReceiptScanner {
        val ready = MutableStateFlow(false)
        var nextResult: ReceiptScanResult = ReceiptScanResult.Failed

        override fun observeReady(): Flow<Boolean> = ready

        override suspend fun scan(
            jpegBytes: ByteArray,
            categories: List<ReceiptScanCategory>,
            today: LocalDate,
            languageTag: String,
        ): ReceiptScanResult = nextResult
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
