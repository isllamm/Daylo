package app.daylo.feature.expenses.domain.repository

import app.daylo.core.common.Money
import app.daylo.feature.expenses.domain.model.Category
import app.daylo.feature.expenses.domain.model.Expense
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

interface ExpenseRepository {
    /** All categories, built-in ones first. The built-in ones are added the first time this is read. */
    fun observeCategories(): Flow<List<Category>>

    /** Newest first. */
    fun observeMonth(month: YearMonth): Flow<List<Expense>>

    fun observeTotal(month: YearMonth): Flow<Money>

    suspend fun expense(id: Long): Expense?

    /** The category of the newest expense, so a new expense starts there. */
    suspend fun lastCategoryId(): Long?

    /** Adds ([id] null) or updates an expense. Returns its id. */
    suspend fun save(id: Long?, amount: Money, categoryId: Long, note: String, date: LocalDate, receipt: String?): Long

    /** Deletes the expense and its receipt photo. */
    suspend fun delete(id: Long)

    suspend fun addCategory(name: String, colorArgb: Long): Long

    /** Writes a paid bill's expense in the built-in "Bills" category. */
    suspend fun addBillPayment(billId: Long, amount: Money, note: String, date: LocalDate): Long
}

/**
 * Receipt photos, kept as small JPEG files in the app's own folder. Only the file name goes
 * in the database. The photos are not in the backup file.
 */
interface ReceiptPhotos {
    /** Opens the camera or the photo picker. Returns the photo made smaller, or null when cancelled. */
    suspend fun take(fromCamera: Boolean): ByteArray?

    /** Writes a photo and returns its new name. */
    suspend fun save(photo: ByteArray): String

    /** Null when the photo isn't on this phone (for example after restoring a backup on a new phone). */
    suspend fun load(name: String): ByteArray?

    suspend fun delete(name: String)
}
