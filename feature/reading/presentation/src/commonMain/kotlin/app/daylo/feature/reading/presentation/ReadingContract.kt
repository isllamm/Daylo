package app.daylo.feature.reading.presentation

import app.daylo.feature.reading.domain.model.Book
import app.daylo.feature.reading.domain.model.BookError
import app.daylo.feature.reading.domain.model.BookStatus

data class ReadingState(
    val loading: Boolean = true,
    val reading: List<Book> = emptyList(),
    val want: List<Book> = emptyList(),
    /** Newest first. */
    val finished: List<Book> = emptyList(),
    val finishedThisYear: Int = 0,
    /** Books whose button was just pressed, so a double tap counts once. */
    val busy: Set<Long> = emptySet(),
) {
    val isEmpty: Boolean get() = reading.isEmpty() && want.isEmpty() && finished.isEmpty()
}

sealed interface ReadingIntent {
    data object Add : ReadingIntent
    data class Open(val bookId: Long) : ReadingIntent
    data class ReadMore(val bookId: Long) : ReadingIntent
    data class Finish(val bookId: Long) : ReadingIntent
}

sealed interface ReadingEffect {
    data object Add : ReadingEffect
    data class Open(val bookId: Long) : ReadingEffect
    data class Finished(val title: String) : ReadingEffect
}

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
