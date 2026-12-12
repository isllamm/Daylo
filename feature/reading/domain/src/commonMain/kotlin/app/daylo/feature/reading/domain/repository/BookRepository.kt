package app.daylo.feature.reading.domain.repository

import app.daylo.feature.reading.domain.model.Book
import kotlinx.coroutines.flow.Flow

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
