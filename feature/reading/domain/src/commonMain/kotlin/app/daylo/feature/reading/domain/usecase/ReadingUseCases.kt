package app.daylo.feature.reading.domain.usecase

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.feature.reading.domain.model.Book
import app.daylo.feature.reading.domain.model.BookDraft
import app.daylo.feature.reading.domain.model.BookError
import app.daylo.feature.reading.domain.model.BookStatus
import app.daylo.feature.reading.domain.repository.BookRepository
import app.daylo.feature.reading.domain.rules.ReadingRules
import kotlinx.coroutines.flow.Flow

class ObserveBooksUseCase(private val repository: BookRepository) {
    operator fun invoke(): Flow<List<Book>> = repository.observeAll()
}

class GetBookUseCase(private val repository: BookRepository) {
    suspend operator fun invoke(id: Long): Book? = repository.book(id)
}

class SaveBookUseCase(private val repository: BookRepository, private val clock: AppClock) {
    fun check(draft: BookDraft): Set<BookError> = buildSet {
        if (draft.title.isBlank()) add(BookError.TitleMissing)
        val total = draft.totalPages
        if (draft.status == BookStatus.Reading && total != null && total > 0 && draft.currentPage > total) add(BookError.PageAfterEnd)
    }

    suspend operator fun invoke(id: Long?, draft: BookDraft): Set<BookError> {
        val errors = check(draft)
        if (errors.isNotEmpty()) return errors
        val old = id?.let { repository.book(it) }
        repository.save(ReadingRules.apply(old, draft, clock.today()))
        return emptySet()
    }
}

class DeleteBookUseCase(private val repository: BookRepository) {
    suspend operator fun invoke(id: Long) = repository.delete(id)
}

/** "+10 pages". Returns the book after the change, or null when it no longer exists. */
class ReadPagesUseCase(private val repository: BookRepository) {
    suspend operator fun invoke(bookId: Long): Book? {
        val book = repository.book(bookId) ?: return null
        val moved = book.copy(currentPage = ReadingRules.pageAfterQuickRead(book))
        repository.save(moved)
        return moved
    }
}

/** Marks a book finished, with an optional rating. */
class FinishBookUseCase(private val repository: BookRepository, private val clock: AppClock) {
    suspend operator fun invoke(bookId: Long, rating: Int? = null): Book? {
        val book = repository.book(bookId) ?: return null
        val draft = BookDraft(book.title, book.author, BookStatus.Finished, book.totalPages, book.currentPage, rating ?: book.rating)
        val finished = ReadingRules.apply(book, draft, clock.today())
        repository.save(finished)
        return finished
    }
}
