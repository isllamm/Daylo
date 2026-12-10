package app.daylo.feature.reading.impl.data

import app.daylo.core.common.AppClock
import app.daylo.core.database.book.BookDao
import app.daylo.core.database.book.BookEntity
import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.reading.api.ReadingToday
import app.daylo.feature.reading.impl.domain.Book
import app.daylo.feature.reading.impl.domain.BookRepository
import app.daylo.feature.reading.impl.domain.BookStatus
import app.daylo.feature.reading.impl.domain.ReadPages
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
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

@Inject
@ContributesBinding(AppScope::class)
class ReadingTodayProvider(
    private val repository: BookRepository,
    private val readPages: ReadPages,
) : ReadingToday {
    override fun observeReadingNow(): Flow<BookNow?> = repository.observeReadingNow().map { book ->
        book?.let { BookNow(it.id, it.title, it.author, it.currentPage, it.totalPages) }
    }

    override suspend fun addPages(bookId: Long) {
        readPages(bookId)
    }
}
