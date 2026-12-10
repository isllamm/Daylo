package app.daylo.feature.reading.impl.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.reading.impl.domain.Book
import app.daylo.feature.reading.impl.domain.BookRepository
import app.daylo.feature.reading.impl.domain.BookStatus
import app.daylo.feature.reading.impl.domain.FinishBook
import app.daylo.feature.reading.impl.domain.ReadPages
import app.daylo.feature.reading.impl.domain.ReadingRules
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

data class ReadingState(
    val loading: Boolean = true,
    val reading: List<Book> = emptyList(),
    val want: List<Book> = emptyList(),
    /** Newest first. */
    val finished: List<Book> = emptyList(),
    val finishedThisYear: Int = 0,
    /** Books whose button was just pressed, so a double tap counts once. */
    val busy: Set<Long> = emptySet(),
) {
    val isEmpty: Boolean get() = reading.isEmpty() && want.isEmpty() && finished.isEmpty()
}

sealed interface ReadingIntent {
    data object Add : ReadingIntent
    data class Open(val bookId: Long) : ReadingIntent
    data class ReadMore(val bookId: Long) : ReadingIntent
    data class Finish(val bookId: Long) : ReadingIntent
}

sealed interface ReadingEffect {
    data object Add : ReadingEffect
    data class Open(val bookId: Long) : ReadingEffect
    data class Finished(val title: String) : ReadingEffect
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class ReadingViewModel(
    repository: BookRepository,
    private val readPages: ReadPages,
    private val finishBook: FinishBook,
    private val clock: AppClock,
) : MviViewModel<ReadingState, ReadingIntent, ReadingEffect>(ReadingState()) {
    init {
        repository.observeAll()
            .onEach { books -> reduce { arrange(books) } }
            .launchIn(viewModelScope)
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
