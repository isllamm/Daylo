package app.daylo.feature.reading.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.reading.domain.model.Book
import app.daylo.feature.reading.domain.model.BookStatus
import app.daylo.feature.reading.domain.rules.ReadingRules
import app.daylo.feature.reading.domain.usecase.FinishBookUseCase
import app.daylo.feature.reading.domain.usecase.ObserveBooksUseCase
import app.daylo.feature.reading.domain.usecase.ReadPagesUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class ReadingStore(
    private val observeBooks: ObserveBooksUseCase,
    private val readPages: ReadPagesUseCase,
    private val finishBook: FinishBookUseCase,
    private val clock: AppClock,
) : BaseUdfStore<ReadingState, ReadingIntent, ReadingEffect>(ReadingState()) {

    override fun onStart(scope: CoroutineScope) {
        observeBooks()
            .onEach { books -> reduce { arrange(books) } }
            .launchIn(scope)
    }

    private fun ReadingState.arrange(books: List<Book>): ReadingState = copy(
        loading = false,
        reading = books.filter { it.status == BookStatus.Reading },
        want = books.filter { it.status == BookStatus.Want },
        finished = books.filter { it.status == BookStatus.Finished }
            .sortedWith(compareByDescending<Book> { it.finishedOn }.thenByDescending { it.id }),
        finishedThisYear = ReadingRules.finishedIn(clock.today().year, books),
    )

    override suspend fun handle(intent: ReadingIntent) {
        when (intent) {
            ReadingIntent.Add -> send(ReadingEffect.Add)
            is ReadingIntent.Open -> send(ReadingEffect.Open(intent.bookId))
            is ReadingIntent.ReadMore -> once(intent.bookId) { readPages(intent.bookId) }
            is ReadingIntent.Finish -> once(intent.bookId) {
                finishBook(intent.bookId)?.let { send(ReadingEffect.Finished(it.title)) }
            }
        }
    }

    private suspend fun once(bookId: Long, action: suspend () -> Unit) {
        if (bookId in state.value.busy) return
        reduce { copy(busy = busy + bookId) }
        try {
            action()
        } finally {
            reduce { copy(busy = busy - bookId) }
        }
    }
}

class ReadingViewModel(store: ReadingStore) :
    UdfViewModel<ReadingState, ReadingIntent, ReadingEffect>(store)
