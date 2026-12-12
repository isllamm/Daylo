package app.daylo.feature.reading.presentation

import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.reading.domain.model.BookDraft
import app.daylo.feature.reading.domain.usecase.DeleteBookUseCase
import app.daylo.feature.reading.domain.usecase.GetBookUseCase
import app.daylo.feature.reading.domain.usecase.SaveBookUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class BookEditStore(
    private val bookId: Long?,
    private val getBook: GetBookUseCase,
    private val saveBook: SaveBookUseCase,
    private val deleteBook: DeleteBookUseCase,
) : BaseUdfStore<BookEditState, BookEditIntent, BookEditEffect>(BookEditState(isNew = bookId == null)) {

    override fun onStart(scope: CoroutineScope) {
        if (bookId == null) reduce { copy(loading = false) } else scope.launch { load(bookId) }
    }

    private suspend fun load(id: Long) {
        val book = getBook(id)
        reduce {
            if (book == null) {
                copy(loading = false, isNew = true)
            } else {
                copy(
                    loading = false,
                    formVersion = formVersion + 1,
                    title = book.title,
                    author = book.author,
                    status = book.status,
                    totalPages = book.totalPages,
                    currentPage = book.currentPage.takeIf { it > 0 },
                    rating = book.rating,
                )
            }
        }
    }

    override suspend fun handle(intent: BookEditIntent) {
        when (intent) {
            is BookEditIntent.Title -> edit { copy(title = intent.text) }
            is BookEditIntent.Author -> reduce { copy(author = intent.text) }
            is BookEditIntent.Status -> edit { copy(status = intent.status) }
            is BookEditIntent.TotalPages -> edit { copy(totalPages = intent.pages) }
            is BookEditIntent.CurrentPage -> edit { copy(currentPage = intent.page) }
            is BookEditIntent.Rate -> reduce { copy(rating = if (rating == intent.stars) null else intent.stars) }
            BookEditIntent.Save -> save()
            BookEditIntent.Delete -> reduce { copy(confirmDelete = true) }
            BookEditIntent.CancelDelete -> reduce { copy(confirmDelete = false) }
            BookEditIntent.ConfirmDelete -> {
                if (bookId == null) return
                deleteBook(bookId)
                send(BookEditEffect.Deleted)
            }
            BookEditIntent.Back -> send(BookEditEffect.Back)
        }
    }

    /** Once errors show, they update as you type, so they go away when fixed. */
    private fun edit(change: BookEditState.() -> BookEditState) = reduce {
        val next = change()
        if (next.errors.isEmpty()) next else next.copy(errors = saveBook.check(next.draft()))
    }

    private suspend fun save() {
        val current = state.value
        if (current.saving || current.loading) return
        reduce { copy(saving = true) }
        val errors = saveBook(bookId, current.draft())
        reduce { copy(saving = false, errors = errors) }
        if (errors.isEmpty()) send(BookEditEffect.Saved)
    }
}

class BookEditViewModel(store: BookEditStore) :
    UdfViewModel<BookEditState, BookEditIntent, BookEditEffect>(store)

private fun BookEditState.draft() = BookDraft(title, author, status, totalPages, currentPage ?: 0, rating)
