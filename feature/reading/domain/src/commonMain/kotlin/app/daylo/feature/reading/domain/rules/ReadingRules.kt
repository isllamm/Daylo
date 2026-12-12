package app.daylo.feature.reading.domain.rules

import app.daylo.feature.reading.api.ReadingDefaults
import app.daylo.feature.reading.domain.model.Book
import app.daylo.feature.reading.domain.model.BookDraft
import app.daylo.feature.reading.domain.model.BookStatus
import kotlinx.datetime.LocalDate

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
