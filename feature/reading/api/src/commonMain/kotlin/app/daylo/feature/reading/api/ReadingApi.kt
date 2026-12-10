package app.daylo.feature.reading.api

import kotlinx.coroutines.flow.Flow

/** The book you are reading, as Today shows it. [totalPages] is null when the book's length is unknown. */
data class BookNow(val bookId: Long, val title: String, val author: String, val currentPage: Int, val totalPages: Int?)

object ReadingDefaults {
    /** The quick "+10 pages" button, on Today and in Reading. */
    const val QUICK_PAGES = 10
}

/** What Today shows about reading. */
interface ReadingToday {
    /** The book you read last, or null when you are not reading one. */
    fun observeReadingNow(): Flow<BookNow?>

    /** Moves the book forward by a few pages (never past its last page). */
    suspend fun addPages(bookId: Long)
}
