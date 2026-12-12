package app.daylo.feature.expenses.impl.presentation

import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.common.today
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.expenses.impl.domain.AddCategory
import app.daylo.feature.expenses.impl.domain.BuiltInCategories
import app.daylo.feature.expenses.impl.domain.Category
import app.daylo.feature.expenses.impl.domain.ExpenseDraft
import app.daylo.feature.expenses.impl.domain.ExpenseError
import app.daylo.feature.expenses.impl.domain.ExpenseRepository
import app.daylo.feature.expenses.impl.domain.ReceiptPhotos
import app.daylo.feature.expenses.impl.domain.SaveExpense
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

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
    data object Back : ExpenseEditIntent
}

sealed interface ExpenseEditEffect {
    data object Saved : ExpenseEditEffect
    data object Deleted : ExpenseEditEffect
    data object Back : ExpenseEditEffect

    /** The camera or photo couldn't be opened; the screen stays. */
    data object PhotoFailed : ExpenseEditEffect
}

/** Add ([expenseId] null) or edit an expense. */
@AssistedInject
class ExpenseEditViewModel(
    @Assisted private val expenseId: Long?,
    private val repository: ExpenseRepository,
    private val saveExpense: SaveExpense,
    private val addCategory: AddCategory,
    private val photos: ReceiptPhotos,
    clock: AppClock,
) : MviViewModel<ExpenseEditState, ExpenseEditIntent, ExpenseEditEffect>(
    clock.today().let { ExpenseEditState(isNew = expenseId == null, date = it, today = it) },
) {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class, binding = binding<ManualViewModelAssistedFactory>())
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(expenseId: Long?): ExpenseEditViewModel
    }

    init {
        repository.observeCategories()
            .onEach { categories -> reduce { copy(categories = categories) } }
            .launchIn(viewModelScope)
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        if (expenseId == null) {
            val last = repository.lastCategoryId()
            reduce { copy(loading = false, categoryId = last) }
            return
        }
        val expense = repository.expense(expenseId)
        val photo = expense?.receipt?.let { photos.load(it) }
        reduce {
            if (expense == null) {
                copy(loading = false)
            } else {
                copy(
                    loading = false,
                    formVersion = formVersion + 1,
                    amount = expense.amount,
                    note = expense.note,
                    categoryId = expense.categoryId,
                    date = expense.date,
                    fromBill = expense.billId != null,
                    receipt = expense.receipt,
                    photo = photo,
                    photoMissing = expense.receipt != null && photo == null,
                )
            }
        }
    }

    override suspend fun handle(intent: ExpenseEditIntent) {
        when (intent) {
            is ExpenseEditIntent.Amount -> edit { copy(amount = intent.amount) }
            is ExpenseEditIntent.Note -> reduce { copy(note = intent.text) }
            is ExpenseEditIntent.PickCategory -> edit { copy(categoryId = intent.categoryId) }
            is ExpenseEditIntent.Date -> reduce { copy(date = intent.date) }
            is ExpenseEditIntent.ExpandDate -> reduce { copy(dateExpanded = intent.expanded) }
            is ExpenseEditIntent.OpenNewCategory -> reduce {
                copy(newCategoryOpen = intent.open, newCategoryName = "", newCategoryError = false)
            }
            is ExpenseEditIntent.NewCategoryName -> reduce { copy(newCategoryName = intent.text, newCategoryError = false) }
            is ExpenseEditIntent.NewCategoryColor -> reduce { copy(newCategoryColor = intent.colorArgb) }
            is ExpenseEditIntent.AddCategory -> {
                val current = state.value
                val id = addCategory(current.newCategoryName, current.newCategoryColor, current.categories, intent.builtInNames)
                if (id == null) {
                    reduce { copy(newCategoryError = true) }
                } else {
                    edit { copy(categoryId = id, newCategoryOpen = false, newCategoryName = "") }
                }
            }
            ExpenseEditIntent.Save -> save()
            ExpenseEditIntent.Delete -> reduce { copy(confirmDelete = true) }
            ExpenseEditIntent.CancelDelete -> reduce { copy(confirmDelete = false) }
            ExpenseEditIntent.ConfirmDelete -> {
                if (expenseId == null) return
                repository.delete(expenseId)
                send(ExpenseEditEffect.Deleted)
            }
            is ExpenseEditIntent.AddPhoto -> addPhoto(intent.fromCamera)
            ExpenseEditIntent.RemovePhoto -> reduce {
                copy(photo = null, photoChanged = true, photoMissing = false, photoOpen = false)
            }
            ExpenseEditIntent.TogglePhoto -> reduce { copy(photoOpen = !photoOpen) }
            ExpenseEditIntent.Back -> send(ExpenseEditEffect.Back)
        }
    }

    private suspend fun addPhoto(fromCamera: Boolean) {
        if (state.value.photoBusy) return
        reduce { copy(photoBusy = true) }
        val photo = try {
            photos.take(fromCamera)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            send(ExpenseEditEffect.PhotoFailed)
            null
        } finally {
            reduce { copy(photoBusy = false) }
        }
        if (photo != null) reduce { copy(photo = photo, photoChanged = true, photoMissing = false) }
    }

    /** A change that may fix a problem: once Save was tapped, the problems list follows the form. */
    private fun edit(change: ExpenseEditState.() -> ExpenseEditState) = reduce {
        val next = change()
        if (next.errors.isEmpty()) next else next.copy(errors = saveExpense.check(next.draft()))
    }

    private suspend fun save() {
        val current = state.value
        if (current.saving || current.loading) return
        val found = saveExpense.check(current.draft())
        if (found.isNotEmpty()) {
            reduce { copy(errors = found) }
            return
        }
        reduce { copy(saving = true) }
        // A new photo is written only now, so leaving without saving leaves no file behind.
        val receipt = when {
            !current.photoChanged -> current.receipt
            current.photo != null -> photos.save(current.photo)
            else -> null
        }
        val errors = saveExpense(expenseId, current.draft().copy(receipt = receipt))
        reduce { copy(saving = false, errors = errors) }
        if (errors.isEmpty()) {
            val old = current.receipt
            if (old != null && old != receipt) photos.delete(old)
            send(ExpenseEditEffect.Saved)
        }
    }
}

private fun ExpenseEditState.draft() = ExpenseDraft(amount, categoryId, note, date)
