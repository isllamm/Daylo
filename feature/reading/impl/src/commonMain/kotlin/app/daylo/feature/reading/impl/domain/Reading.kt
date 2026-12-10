package app.daylo.feature.reading.impl.domain

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.feature.reading.api.ReadingDefaults
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

enum class BookStatus { Want, Reading, Finished }

data class Book(
    val id: Long,
    val title: String,
    val author: String,
    val status: BookStatus,
    /** Null when you don't know how long the book is. */
    val totalPages: Int?,
    val currentPage: Int,
    /** 1 to 5 stars, only for finished books. */
    val rating: Int?,
    val startedOn: LocalDate?,
    val finishedOn: LocalDate?,
) {
    val progress: Float
        get() = when {
            status == BookStatus.Finished -> 1f
            totalPages == null || totalPages <= 0 -> 0f
            else -> (currentPage.toFloat() / totalPages).coerceIn(0f, 1f)
        }

    /** At the last page, so the next step is "Finished". */
    val atEnd: Boolean get() = totalPages != null && currentPage >= totalPages
}

data class BookDraft(
    val title: String,
    val author: String,
    val status: BookStatus,
    val totalPages: Int?,
    val currentPage: Int,
    val rating: Int?,
)

enum class BookError { TitleMissing, PageAfterEnd }

interface BookRepository {
    /** Reading first (last touched first), then want to read, then finished (newest first). */
    fun observeAll(): Flow<List<Book>>

    fun observeBook(id: Long): Flow<Book?>

    /** The "reading" book touched last. */
    fun observeReadingNow(): Flow<Book?>

    suspend fun book(id: Long): Book?

    /** Adds ([Book.id] 0) or replaces a book. Returns its id. */
    suspend fun save(book: Book): Long

    suspend fun delete(id: Long)
}

object ReadingRules {
    const val QUICK_PAGES = ReadingDefaults.QUICK_PAGES
    const val MAX_PAGES = 20_000
    val RATINGS = 1..5

    /** The page after reading [QUICK_PAGES] more, never past the end. */
    fun pageAfterQuickRead(book: Book): Int {
        val next = book.currentPage + QUICK_PAGES
        return book.totalPages?.let { next.coerceAtMost(it) } ?: next.coerceAtMost(MAX_PAGES)
    }

    /**
     * The book as it should be saved. Starting to read sets the start date; finishing sets the finish date
     * and the last page. Going back to "want to read" forgets both dates.
     */
    fun apply(old: Book?, draft: BookDraft, today: LocalDate): Book {
        val totalPages = draft.totalPages?.takeIf { it > 0 }
        val (startedOn, finishedOn) = when (draft.status) {
            BookStatus.Want -> null to null
            BookStatus.Reading -> (old?.startedOn ?: today) to null
            BookStatus.Finished -> (old?.startedOn ?: today) to (old?.finishedOn?.takeIf { old.status == BookStatus.Finished } ?: today)
        }
        val currentPage = when (draft.status) {
            BookStatus.Finished -> totalPages ?: draft.currentPage
            BookStatus.Want -> 0
            BookStatus.Reading -> draft.currentPage
        }.coerceIn(0, MAX_PAGES)
        return Book(
            id = old?.id ?: 0,
            title = draft.title.trim(),
            author = draft.author.trim(),
            status = draft.status,
            totalPages = totalPages,
            currentPage = currentPage,
            rating = draft.rating?.takeIf { draft.status == BookStatus.Finished && it in RATINGS },
            startedOn = startedOn,
            finishedOn = finishedOn,
        )
    }

    /** How many books were finished in [year]. */
    fun finishedIn(year: Int, books: List<Book>): Int =
        books.count { it.status == BookStatus.Finished && it.finishedOn?.year == year }
}

@Inject
class SaveBook(private val repository: BookRepository, private val clock: AppClock) {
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

/** "+10 pages". Returns the book after the change, or null when it no longer exists. */
@Inject
class ReadPages(private val repository: BookRepository) {
    suspend operator fun invoke(bookId: Long): Book? {
        val book = repository.book(bookId) ?: return null
        val moved = book.copy(currentPage = ReadingRules.pageAfterQuickRead(book))
        repository.save(moved)
        return moved
    }
}

/** Marks a book finished, with an optional rating. */
@Inject
class FinishBook(private val repository: BookRepository, private val clock: AppClock) {
    suspend operator fun invoke(bookId: Long, rating: Int? = null): Book? {
        val book = repository.book(bookId) ?: return null
        val draft = BookDraft(book.title, book.author, BookStatus.Finished, book.totalPages, book.currentPage, rating ?: book.rating)
        val finished = ReadingRules.apply(book, draft, clock.today())
        repository.save(finished)
        return finished
    }
}
