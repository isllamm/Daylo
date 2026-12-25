package app.daylo.feature.expenses.presentation

import app.daylo.core.common.Money
import app.daylo.feature.expenses.domain.model.BudgetSettings
import app.daylo.feature.expenses.domain.model.CapturedTransaction
import app.daylo.feature.expenses.domain.model.Category
import app.daylo.feature.expenses.domain.model.ExpenseError
import app.daylo.feature.expenses.domain.model.MonthSummary
import app.daylo.feature.expenses.domain.model.SafeToSpendSummary
import app.daylo.feature.expenses.domain.rules.BuiltInCategories
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

data class ExpensesState(
    val loading: Boolean = true,
    val today: LocalDate,
    val month: YearMonth,
    val summary: MonthSummary? = null,
    val categories: Map<Long, Category> = emptyMap(),
    val budgetSettings: BudgetSettings = BudgetSettings(),
    val safeToSpend: SafeToSpendSummary? = null,
    val pendingCaptures: List<CapturedTransaction> = emptyList(),
    val budgetEditorOpen: Boolean = false,
    val budgetFormVersion: Int = 0,
    val budgetInput: Money? = null,
    val cycleDayInput: Int = 1,
    val pasteInput: String = "",
    val pasteFormVersion: Int = 0,
) {
    /** You can't look at months that haven't started yet. */
    val canGoForward: Boolean get() = month < today.yearMonth
    val isCurrentMonth: Boolean get() = month == today.yearMonth
}

sealed interface ExpensesIntent {
    data object PreviousMonth : ExpensesIntent
    data object NextMonth : ExpensesIntent
    data object Add : ExpensesIntent
    data class Open(val expenseId: Long) : ExpensesIntent
    data object ToggleBudgetEditor : ExpensesIntent
    data class BudgetAmountInput(val amount: Money?) : ExpensesIntent
    data class CycleDayInput(val day: Int) : ExpensesIntent
    data object SaveBudget : ExpensesIntent
    data class PasteInputChanged(val text: String) : ExpensesIntent
    data object ParsePastedInput : ExpensesIntent
    data class ConfirmCapture(val id: Long) : ExpensesIntent
    data class DismissCapture(val id: Long) : ExpensesIntent

    /** The screen came back: the day may have changed. */
    data object Refresh : ExpensesIntent
}

sealed interface ExpensesEffect {
    data object Add : ExpensesEffect
    data class Open(val expenseId: Long) : ExpensesEffect
    data object BudgetSaved : ExpensesEffect
    data object CaptureConfirmed : ExpensesEffect
    data object MessageCaptured : ExpensesEffect
    data object MessageNotRecognized : ExpensesEffect
}

data class ExpenseEditState(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    /** Changes when a saved expense finishes loading, so the text boxes start with its text. */
    val formVersion: Int = 0,
    val amount: Money? = null,
    val note: String = "",
    val categoryId: Long? = null,
    val date: LocalDate,
    val today: LocalDate,
    val dateExpanded: Boolean = false,
    val categories: List<Category> = emptyList(),
    val fromBill: Boolean = false,
    val newCategoryOpen: Boolean = false,
    val newCategoryName: String = "",
    val newCategoryColor: Long = BuiltInCategories.colors.first(),
    val newCategoryError: Boolean = false,
    /** Shown only after the first Save tap. */
    val errors: Set<ExpenseError> = emptySet(),
    val saving: Boolean = false,
    val confirmDelete: Boolean = false,
    /** The saved receipt photo's name. */
    val receipt: String? = null,
    /** The photo shown: the saved one, or a new one that is written on Save. */
    val photo: ByteArray? = null,
    /** The photo was added, replaced or removed since the expense was opened. */
    val photoChanged: Boolean = false,
    /** A saved photo that isn't on this phone (a backup restored on another phone). */
    val photoMissing: Boolean = false,
    /** The camera or photo picker is open. */
    val photoBusy: Boolean = false,
    /** The photo is shown whole instead of as a strip. */
    val photoOpen: Boolean = false,
    val aiReady: Boolean = false,
    val scanningReceipt: Boolean = false,
)

sealed interface ExpenseEditIntent {
    data class Amount(val amount: Money?) : ExpenseEditIntent
    data class Note(val text: String) : ExpenseEditIntent
    data class PickCategory(val categoryId: Long) : ExpenseEditIntent
    data class Date(val date: LocalDate) : ExpenseEditIntent
    data class ExpandDate(val expanded: Boolean) : ExpenseEditIntent
    data class OpenNewCategory(val open: Boolean) : ExpenseEditIntent
    data class NewCategoryName(val text: String) : ExpenseEditIntent
    data class NewCategoryColor(val colorArgb: Long) : ExpenseEditIntent

    /** [builtInNames] are the built-in category names in the app's language, which can't be used again. */
    data class AddCategory(val builtInNames: Set<String>) : ExpenseEditIntent
    data object Save : ExpenseEditIntent
    data object Delete : ExpenseEditIntent
    data object ConfirmDelete : ExpenseEditIntent
    data object CancelDelete : ExpenseEditIntent
    data class AddPhoto(val fromCamera: Boolean) : ExpenseEditIntent
    data object RemovePhoto : ExpenseEditIntent
    data object TogglePhoto : ExpenseEditIntent
    data class ScanReceipt(val languageTag: String) : ExpenseEditIntent
    data object Back : ExpenseEditIntent
}

sealed interface ExpenseEditEffect {
    data object Saved : ExpenseEditEffect
    data object Deleted : ExpenseEditEffect
    data object Back : ExpenseEditEffect

    /** The camera or photo couldn't be opened; the screen stays. */
    data object PhotoFailed : ExpenseEditEffect
    data object ReceiptScanned : ExpenseEditEffect
    data object ScanRateLimited : ExpenseEditEffect
    data object ScanOffline : ExpenseEditEffect
    data object ScanFailed : ExpenseEditEffect
}
