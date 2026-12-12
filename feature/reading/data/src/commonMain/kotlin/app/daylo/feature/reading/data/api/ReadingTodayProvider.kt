package app.daylo.feature.reading.data.api

import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.reading.api.ReadingToday
import app.daylo.feature.reading.domain.repository.BookRepository
import app.daylo.feature.reading.domain.usecase.ReadPagesUseCase
import kotlinx.coroutines.flow.Flow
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
