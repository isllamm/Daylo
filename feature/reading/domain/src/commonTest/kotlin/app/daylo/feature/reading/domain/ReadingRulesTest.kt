package app.daylo.feature.reading.domain

import app.daylo.core.testing.TestAppClock
import app.daylo.feature.reading.domain.model.Book
import app.daylo.feature.reading.domain.model.BookDraft
import app.daylo.feature.reading.domain.model.BookError
import app.daylo.feature.reading.domain.model.BookStatus
import app.daylo.feature.reading.domain.repository.BookRepository
import app.daylo.feature.reading.domain.rules.ReadingRules
import app.daylo.feature.reading.domain.usecase.FinishBookUseCase
import app.daylo.feature.reading.domain.usecase.ReadPagesUseCase
import app.daylo.feature.reading.domain.usecase.SaveBookUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

class ReadingRulesTest {
    private val today = LocalDate(2026, 12, 10)
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 21, 0))
    private val repository = MemoryBooks()

    @Test
    fun startingABookSetsTheStartDate() {
        val book = ReadingRules.apply(null, draft(BookStatus.Reading, currentPage = 12), today)
        assertEquals(today, book.startedOn)
        assertNull(book.finishedOn)
        assertEquals(12, book.currentPage)
        assertEquals("Meditations", book.title)
    }

    @Test
    fun finishingKeepsTheStartAndJumpsToTheLastPage() {
        val reading = ReadingRules.apply(null, draft(BookStatus.Reading, currentPage = 100), LocalDate(2026, 11, 1)).copy(id = 4)
        val finished = ReadingRules.apply(reading, draft(BookStatus.Finished, currentPage = 100, rating = 5), today)
        assertEquals(4, finished.id)
        assertEquals(LocalDate(2026, 11, 1), finished.startedOn)
        assertEquals(today, finished.finishedOn)
        assertEquals(254, finished.currentPage)
        assertEquals(5, finished.rating)
        assertEquals(1f, finished.progress)
    }

    @Test
    fun editingAFinishedBookKeepsItsFinishDate() {
        val finished = ReadingRules.apply(null, draft(BookStatus.Finished), LocalDate(2026, 3, 3))
        assertEquals(LocalDate(2026, 3, 3), ReadingRules.apply(finished, draft(BookStatus.Finished, rating = 3), today).finishedOn)
    }

    @Test
    fun wantToReadForgetsDatesPagesAndRating() {
        val finished = ReadingRules.apply(null, draft(BookStatus.Finished, rating = 4), today)
        val want = ReadingRules.apply(finished, draft(BookStatus.Want, currentPage = 50, rating = 4), today)
        assertNull(want.startedOn)
        assertNull(want.finishedOn)
        assertNull(want.rating)
        assertEquals(0, want.currentPage)
    }

    @Test
    fun quickReadingStopsAtTheLastPage() {
        val book = ReadingRules.apply(null, draft(BookStatus.Reading, currentPage = 248), today)
        assertEquals(254, ReadingRules.pageAfterQuickRead(book))
        val unknownLength = ReadingRules.apply(null, draft(BookStatus.Reading, currentPage = 30, totalPages = null), today)
        assertEquals(40, ReadingRules.pageAfterQuickRead(unknownLength))
        assertTrue(book.copy(currentPage = 254).atEnd)
    }

    @Test
    fun countsBooksFinishedThisYear() {
        val books = listOf(
            ReadingRules.apply(null, draft(BookStatus.Finished), LocalDate(2026, 1, 2)),
            ReadingRules.apply(null, draft(BookStatus.Finished), LocalDate(2025, 12, 31)),
            ReadingRules.apply(null, draft(BookStatus.Reading), LocalDate(2026, 5, 5)),
        )
        assertEquals(1, ReadingRules.finishedIn(2026, books))
    }

    @Test
    fun aBookNeedsATitleAndAPageInsideIt() = runTest {
        val save = SaveBookUseCase(repository, clock)
        assertEquals(setOf(BookError.TitleMissing), save(null, draft(BookStatus.Want).copy(title = " ")))
        assertEquals(setOf(BookError.PageAfterEnd), save(null, draft(BookStatus.Reading, currentPage = 300)))
        assertEquals(emptySet(), save(null, draft(BookStatus.Reading, currentPage = 30)))
        assertEquals(today, repository.books.values.single().startedOn)
    }

    @Test
    fun readPagesAndFinishWork() = runTest {
        val id = repository.save(ReadingRules.apply(null, draft(BookStatus.Reading, currentPage = 240), today))
        assertEquals(250, ReadPagesUseCase(repository)(id)?.currentPage)
        assertEquals(254, ReadPagesUseCase(repository)(id)?.currentPage)
        val finished = FinishBookUseCase(repository, clock)(id, rating = 4)
        assertEquals(BookStatus.Finished, finished?.status)
        assertEquals(4, repository.books.getValue(id).rating)
        assertNull(ReadPagesUseCase(repository)(999))
    }

    private fun draft(status: BookStatus, currentPage: Int = 0, rating: Int? = null, totalPages: Int? = 254) =
        BookDraft(" Meditations ", "Marcus Aurelius", status, totalPages, currentPage, rating)

    private class MemoryBooks : BookRepository {
        val books = linkedMapOf<Long, Book>()
        private var nextId = 1L

        override fun observeAll(): Flow<List<Book>> = emptyFlow()
        override fun observeBook(id: Long): Flow<Book?> = emptyFlow()
        override fun observeReadingNow(): Flow<Book?> = emptyFlow()
        override suspend fun book(id: Long): Book? = books[id]
        override suspend fun save(book: Book): Long {
            val id = if (book.id == 0L) nextId++ else book.id
            books[id] = book.copy(id = id)
            return id
        }
        override suspend fun delete(id: Long) {
            books.remove(id)
        }
    }
}
