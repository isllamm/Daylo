package app.daylo.feature.expenses.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.assistant.api.ReceiptScanCategory
import app.daylo.feature.assistant.api.ReceiptScanResult
import app.daylo.feature.expenses.domain.model.ExpenseDraft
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** Add ([expenseId] null) or edit an expense. */
class ExpenseEditStore(
    private val expenseId: Long?,
    private val observeCategories: ObserveCategoriesUseCase,
    private val getLastCategoryId: GetLastExpenseCategoryUseCase,
    private val getExpense: GetExpenseUseCase,
    private val saveExpense: SaveExpenseUseCase,
    private val deleteExpense: DeleteExpenseUseCase,
    private val addCategory: AddCategoryUseCase,
    private val takePhoto: TakeReceiptPhotoUseCase,
    private val savePhoto: SaveReceiptPhotoUseCase,
    private val loadPhoto: LoadReceiptPhotoUseCase,
    private val deletePhoto: DeleteReceiptPhotoUseCase,
    private val observeReceiptScanReady: ObserveReceiptScanReadyUseCase,
    private val scanReceipt: ScanReceiptUseCase,
    private val clock: AppClock,
) : BaseUdfStore<ExpenseEditState, ExpenseEditIntent, ExpenseEditEffect>(
    clock.today().let { ExpenseEditState(isNew = expenseId == null, date = it, today = it) },
) {
    override fun onStart(scope: CoroutineScope) {
        observeCategories()
            .onEach { categories -> reduce { copy(categories = categories) } }
            .launchIn(scope)
        observeReceiptScanReady()
            .onEach { ready -> reduce { copy(aiReady = ready) } }
            .launchIn(scope)
        scope.launch { load() }
    }

    private suspend fun load() {
        if (expenseId == null) {
            val last = getLastCategoryId()
            reduce { copy(loading = false, categoryId = last) }
            return
        }
        val expense = getExpense(expenseId)
        val photo = expense?.receipt?.let { loadPhoto(it) }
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
                deleteExpense(expenseId)
                send(ExpenseEditEffect.Deleted)
            }
            is ExpenseEditIntent.AddPhoto -> addPhoto(intent.fromCamera)
            ExpenseEditIntent.RemovePhoto -> reduce {
                copy(photo = null, photoChanged = true, photoMissing = false, photoOpen = false)
            }
            ExpenseEditIntent.TogglePhoto -> reduce { copy(photoOpen = !photoOpen) }
            is ExpenseEditIntent.ScanReceipt -> runScan(intent.languageTag)
            ExpenseEditIntent.Back -> send(ExpenseEditEffect.Back)
        }
    }

    private suspend fun addPhoto(fromCamera: Boolean) {
        if (state.value.photoBusy) return
        reduce { copy(photoBusy = true) }
        val photo = try {
            takePhoto(fromCamera)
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

    private suspend fun runScan(languageTag: String) {
        val current = state.value
        val photo = current.photo ?: return
        if (current.scanningReceipt) return
        val scanCategories = current.categories.map { category ->
            ReceiptScanCategory(id = category.id, name = category.name.ifBlank { category.key.orEmpty() })
        }
        reduce { copy(scanningReceipt = true) }
        val result = try {
            scanReceipt(
                jpegBytes = photo,
                categories = scanCategories,
                today = clock.today(),
                languageTag = languageTag,
            )
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            ReceiptScanResult.Failed
        } finally {
            reduce { copy(scanningReceipt = false) }
        }
        when (result) {
            is ReceiptScanResult.Success -> {
                val scanned = result.data
                reduce {
                    val nextDate = scanned.date?.let { minOf(it, today) } ?: date
                    val nextNote = scanned.note.ifBlank { scanned.merchant }.ifBlank { note }.take(80)
                    copy(
                        formVersion = formVersion + 1,
                        amount = scanned.amount ?: amount,
                        date = nextDate,
                        note = nextNote,
                        categoryId = scanned.suggestedCategoryId ?: categoryId,
                        errors = emptySet(),
                    )
                }
                send(ExpenseEditEffect.ReceiptScanned)
            }
            is ReceiptScanResult.RateLimited -> send(ExpenseEditEffect.ScanRateLimited)
            ReceiptScanResult.Offline -> send(ExpenseEditEffect.ScanOffline)
            ReceiptScanResult.AiDisabled,
            ReceiptScanResult.MissingApiKey,
            ReceiptScanResult.Failed,
            -> send(ExpenseEditEffect.ScanFailed)
        }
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
            current.photo != null -> savePhoto(current.photo)
            else -> null
        }
        val errors = saveExpense(expenseId, current.draft().copy(receipt = receipt))
        reduce { copy(saving = false, errors = errors) }
        if (errors.isEmpty()) {
            val old = current.receipt
            if (old != null && old != receipt) deletePhoto(old)
            send(ExpenseEditEffect.Saved)
        }
    }
}

class ExpenseEditViewModel(store: ExpenseEditStore) :
    UdfViewModel<ExpenseEditState, ExpenseEditIntent, ExpenseEditEffect>(store)

private fun ExpenseEditState.draft() = ExpenseDraft(amount, categoryId, note, date)
