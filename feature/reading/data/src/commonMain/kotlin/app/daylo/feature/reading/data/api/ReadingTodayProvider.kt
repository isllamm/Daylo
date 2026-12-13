package app.daylo.feature.reading.data.api

import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.reading.api.ReadingAssistantApi
import app.daylo.feature.reading.api.ReadingToday
import app.daylo.feature.reading.domain.model.BookStatus
import app.daylo.feature.reading.domain.repository.BookRepository
import app.daylo.feature.reading.domain.rules.ReadingRules
import app.daylo.feature.reading.domain.usecase.ReadPagesUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ReadingTodayProvider(
    private val repository: BookRepository,
    private val readPages: ReadPagesUseCase,
) : ReadingToday {
    override fun observeReadingNow(): Flow<BookNow?> = repository.observeReadingNow().map { book ->
        book?.let { BookNow(it.id, it.title, it.author, it.currentPage, it.totalPages) }
    }

    override suspend fun addPages(bookId: Long) {
        readPages(bookId)
    }
}

class ReadingAssistantApiImpl(
    private val repository: BookRepository,
) : ReadingAssistantApi {
    override suspend fun listReadingNow(): List<BookNow> = repository.observeAll().first()
        .filter { it.status == BookStatus.Reading }
        .map { BookNow(it.id, it.title, it.author, it.currentPage, it.totalPages) }

    override suspend fun finishedCountInYear(year: Int): Int =
        ReadingRules.finishedIn(year, repository.observeAll().first())

    override suspend fun addPages(bookId: Long, pages: Int): BookNow? {
        val book = repository.book(bookId) ?: return null
        val step = pages.coerceAtLeast(1)
        val rawNext = book.currentPage + step
        val clamped = book.totalPages?.let { rawNext.coerceAtMost(it) } ?: rawNext.coerceAtMost(ReadingRules.MAX_PAGES)
        val updated = book.copy(currentPage = clamped)
        repository.save(updated)
        return BookNow(updated.id, updated.title, updated.author, updated.currentPage, updated.totalPages)
    }
}
