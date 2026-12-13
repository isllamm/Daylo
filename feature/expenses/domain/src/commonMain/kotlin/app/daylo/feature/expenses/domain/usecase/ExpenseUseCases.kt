package app.daylo.feature.expenses.domain.usecase

import app.daylo.feature.assistant.api.ReceiptScanCategory
import app.daylo.feature.assistant.api.ReceiptScanResult
import app.daylo.feature.assistant.api.ReceiptScanner
import app.daylo.feature.expenses.domain.model.Category
import app.daylo.feature.expenses.domain.model.Expense
import app.daylo.feature.expenses.domain.model.ExpenseDraft
import app.daylo.feature.expenses.domain.model.ExpenseError
import app.daylo.feature.expenses.domain.repository.ExpenseRepository
import app.daylo.feature.expenses.domain.repository.ReceiptPhotos
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

class ObserveCategoriesUseCase(private val repository: ExpenseRepository) {
    operator fun invoke(): Flow<List<Category>> = repository.observeCategories()
}

class ObserveMonthExpensesUseCase(private val repository: ExpenseRepository) {
    operator fun invoke(month: YearMonth): Flow<List<Expense>> = repository.observeMonth(month)
}

class GetExpenseUseCase(private val repository: ExpenseRepository) {
    suspend operator fun invoke(id: Long): Expense? = repository.expense(id)
}

class GetLastExpenseCategoryUseCase(private val repository: ExpenseRepository) {
    suspend operator fun invoke(): Long? = repository.lastCategoryId()
}

class SaveExpenseUseCase(private val repository: ExpenseRepository) {
    fun check(draft: ExpenseDraft): Set<ExpenseError> = buildSet {
        if (draft.amount == null || draft.amount.piasters <= 0) add(ExpenseError.AmountMissing)
        if (draft.categoryId == null) add(ExpenseError.CategoryMissing)
    }

    /** Saves and returns no errors, or returns what to fix. */
    suspend operator fun invoke(id: Long?, draft: ExpenseDraft): Set<ExpenseError> {
        val errors = check(draft)
        if (errors.isNotEmpty()) return errors
        repository.save(id, draft.amount!!, draft.categoryId!!, draft.note.trim(), draft.date, draft.receipt)
        return emptySet()
    }
}

class DeleteExpenseUseCase(private val repository: ExpenseRepository) {
    suspend operator fun invoke(id: Long) = repository.delete(id)
}

class AddCategoryUseCase(private val repository: ExpenseRepository) {
    /** Returns the new category's id, or null when the name is empty or already used. */
    suspend operator fun invoke(name: String, colorArgb: Long, existing: List<Category>, builtInNames: Set<String>): Long? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val taken = existing.map { it.name.lowercase() }.toSet() + builtInNames.map { it.lowercase() }
        if (trimmed.lowercase() in taken) return null
        return repository.addCategory(trimmed, colorArgb)
    }
}

class TakeReceiptPhotoUseCase(private val photos: ReceiptPhotos) {
    suspend operator fun invoke(fromCamera: Boolean): ByteArray? = photos.take(fromCamera)
}

class SaveReceiptPhotoUseCase(private val photos: ReceiptPhotos) {
    suspend operator fun invoke(photo: ByteArray): String = photos.save(photo)
}

class LoadReceiptPhotoUseCase(private val photos: ReceiptPhotos) {
    suspend operator fun invoke(name: String): ByteArray? = photos.load(name)
}

class DeleteReceiptPhotoUseCase(private val photos: ReceiptPhotos) {
    suspend operator fun invoke(name: String) = photos.delete(name)
}

class ObserveReceiptScanReadyUseCase(private val scanner: ReceiptScanner) {
    operator fun invoke(): Flow<Boolean> = scanner.observeReady()
}

class ScanReceiptUseCase(private val scanner: ReceiptScanner) {
    suspend operator fun invoke(
        jpegBytes: ByteArray,
        categories: List<ReceiptScanCategory>,
        today: LocalDate,
        languageTag: String,
    ): ReceiptScanResult = scanner.scan(jpegBytes, categories, today, languageTag)
}
