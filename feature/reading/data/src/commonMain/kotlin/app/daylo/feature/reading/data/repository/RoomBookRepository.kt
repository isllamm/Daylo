package app.daylo.feature.reading.data.repository

import app.daylo.core.common.AppClock
import app.daylo.core.database.book.BookDao
import app.daylo.core.database.book.BookEntity
import app.daylo.feature.reading.domain.model.Book
import app.daylo.feature.reading.domain.model.BookStatus
import app.daylo.feature.reading.domain.repository.BookRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

class RoomBookRepository(
    private val books: BookDao,
    private val clock: AppClock,
) : BookRepository {
    override fun observeAll(): Flow<List<Book>> = books.observeAll().map { rows -> rows.map { it.toBook() } }

    override fun observeBook(id: Long): Flow<Book?> = books.observeById(id).map { it?.toBook() }

    override fun observeReadingNow(): Flow<Book?> = books.observeReadingNow().map { it?.toBook() }

    override suspend fun book(id: Long): Book? = books.byId(id)?.toBook()

    override suspend fun save(book: Book): Long {
        val now = clock.now().toEpochMilliseconds()
        val existing = if (book.id == 0L) null else books.byId(book.id)
        val row = BookEntity(
            id = existing?.id ?: 0,
            title = book.title,
            author = book.author,
            status = book.status.code,
            totalPages = book.totalPages,
            currentPage = book.currentPage,
            rating = book.rating,
            startedOn = book.startedOn?.toEpochDays(),
            finishedOn = book.finishedOn?.toEpochDays(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        return if (existing == null) {
            books.insert(row)
        } else {
            books.update(row)
            row.id
        }
    }

    override suspend fun delete(id: Long) = books.delete(id)
}

private val BookStatus.code: String
    get() = when (this) {
        BookStatus.Want -> "want"
        BookStatus.Reading -> "reading"
        BookStatus.Finished -> "finished"
    }

private fun BookEntity.toBook() = Book(
    id = id,
    title = title,
    author = author,
    status = BookStatus.entries.firstOrNull { it.code == status } ?: BookStatus.Want,
    totalPages = totalPages,
    currentPage = currentPage,
    rating = rating,
    startedOn = startedOn?.let { LocalDate.fromEpochDays(it) },
    finishedOn = finishedOn?.let { LocalDate.fromEpochDays(it) },
)
