package app.daylo.feature.reading.impl.presentation

import androidx.lifecycle.viewModelScope
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.reading.impl.domain.BookDraft
import app.daylo.feature.reading.impl.domain.BookError
import app.daylo.feature.reading.impl.domain.BookRepository
import app.daylo.feature.reading.impl.domain.BookStatus
import app.daylo.feature.reading.impl.domain.SaveBook
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.launch

data class BookEditState(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    /** Changes when a saved book loads, so the text boxes refill. */
    val formVersion: Int = 0,
    val title: String = "",
    val author: String = "",
    val status: BookStatus = BookStatus.Reading,
    val totalPages: Int? = null,
    val currentPage: Int? = null,
    val rating: Int? = null,
    val errors: Set<BookError> = emptySet(),
    val saving: Boolean = false,
    val confirmDelete: Boolean = false,
)

sealed interface BookEditIntent {
    data class Title(val text: String) : BookEditIntent
    data class Author(val text: String) : BookEditIntent
    data class Status(val status: BookStatus) : BookEditIntent
    data class TotalPages(val pages: Int?) : BookEditIntent
    data class CurrentPage(val page: Int?) : BookEditIntent
    /** Tapping the chosen star again clears the rating. */
    data class Rate(val stars: Int) : BookEditIntent
    data object Save : BookEditIntent
    data object Delete : BookEditIntent
    data object ConfirmDelete : BookEditIntent
    data object CancelDelete : BookEditIntent
    data object Back : BookEditIntent
}

sealed interface BookEditEffect {
    data object Saved : BookEditEffect
    data object Deleted : BookEditEffect
    data object Back : BookEditEffect
}

@AssistedInject
class BookEditViewModel(
    @Assisted private val bookId: Long?,
    private val repository: BookRepository,
    private val saveBook: SaveBook,
) : MviViewModel<BookEditState, BookEditIntent, BookEditEffect>(BookEditState(isNew = bookId == null)) {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class, binding = binding<ManualViewModelAssistedFactory>())
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(bookId: Long?): BookEditViewModel
    }

    init {
        if (bookId == null) reduce { copy(loading = false) } else viewModelScope.launch { load(bookId) }
    }

    private suspend fun load(id: Long) {
        val book = repository.book(id)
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
                repository.delete(bookId)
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

private fun BookEditState.draft() = BookDraft(title, author, status, totalPages, currentPage ?: 0, rating)
