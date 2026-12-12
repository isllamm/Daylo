package app.daylo.feature.expenses.impl.domain

import app.daylo.core.common.Money
import app.daylo.core.common.sum
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

/** An expense category. Built-in ones have a [key] (shown in the app's language); ones you add keep [name]. */
data class Category(val id: Long, val key: String?, val name: String, val colorArgb: Long)

data class Expense(
    val id: Long,
    val amount: Money,
    val categoryId: Long?,
    val note: String,
    val date: LocalDate,
    /** Set when the expense came from a paid bill. */
    val billId: Long?,
    /** The receipt photo's name, see [ReceiptPhotos]. */
    val receipt: String? = null,
)

data class ExpenseDraft(
    val amount: Money?,
    val categoryId: Long?,
    val note: String,
    val date: LocalDate,
    val receipt: String? = null,
)

enum class ExpenseError { AmountMissing, CategoryMissing }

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

/** The categories every new install starts with, in this order. Names are shown from strings by [key]. */
object BuiltInCategories {
    const val BILLS = "bills"

    data class Seed(val key: String, val englishName: String, val colorArgb: Long)

    val all = listOf(
        Seed("food", "Food", 0xFFFF8A1F),
        Seed("transport", "Transport", 0xFF6E86FF),
        Seed("home", "Home", 0xFFB98CFF),
        Seed("fun", "Fun", 0xFFFF6B6B),
        Seed(BILLS, "Bills", 0xFFFFD23F),
        Seed("health", "Health", 0xFF2ED47A),
    )

    /** Colors offered for a new category: the app's section colors. */
    val colors = listOf(0xFFFF8A1F, 0xFF6E86FF, 0xFFB98CFF, 0xFFFF6B6B, 0xFFFFD23F, 0xFF2ED47A, 0xFF3CC8FF, 0xFFC5F05A)
}

/** How much went to one category ([categoryId] null: expenses whose category was deleted). */
data class CategoryShare(val categoryId: Long?, val total: Money)

data class DayExpenses(val date: LocalDate, val total: Money, val expenses: List<Expense>)

data class MonthSummary(
    val month: YearMonth,
    val total: Money,
    /** Biggest first. */
    val byCategory: List<CategoryShare>,
    /** One amount per day of the month: index 0 is the 1st. */
    val byDay: List<Money>,
    /** Days that have expenses, newest first. */
    val days: List<DayExpenses>,
)

object MonthMath {
    fun summarize(month: YearMonth, expenses: List<Expense>): MonthSummary {
        val inMonth = expenses.filter { it.date.yearMonth == month }
        val byCategory = inMonth.groupBy { it.categoryId }
            .map { (id, list) -> CategoryShare(id, list.map { it.amount }.sum()) }
            .sortedByDescending { it.total }
        val perDay = inMonth.groupBy { it.date }
        val byDay = (1..month.numberOfDays).map { day ->
            perDay[LocalDate(month.year, month.month, day)].orEmpty().map { it.amount }.sum()
        }
        val days = perDay.entries
            .sortedByDescending { it.key }
            .map { (date, list) -> DayExpenses(date, list.map { it.amount }.sum(), list) }
        return MonthSummary(month, inMonth.map { it.amount }.sum(), byCategory, byDay, days)
    }

    /** Whole percent of [part] in [total], so the legend can say "42%". */
    fun percent(part: Money, total: Money): Int =
        if (total.piasters <= 0) 0 else ((part.piasters * 100 + total.piasters / 2) / total.piasters).toInt()
}

@Inject
class SaveExpense(private val repository: ExpenseRepository) {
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

@Inject
class AddCategory(private val repository: ExpenseRepository) {
    /** Returns the new category's id, or null when the name is empty or already used. */
    suspend operator fun invoke(name: String, colorArgb: Long, existing: List<Category>, builtInNames: Set<String>): Long? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val taken = existing.map { it.name.lowercase() }.toSet() + builtInNames.map { it.lowercase() }
        if (trimmed.lowercase() in taken) return null
        return repository.addCategory(trimmed, colorArgb)
    }
}
