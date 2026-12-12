package app.daylo.feature.reading.presentation.di

import app.daylo.feature.reading.presentation.BookEditStore
import app.daylo.feature.reading.presentation.BookEditViewModel
import app.daylo.feature.reading.presentation.ReadingStore
import app.daylo.feature.reading.presentation.ReadingViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val readingPresentationModule = module {
    factory { ReadingStore(get(), get(), get(), get()) }
    viewModel { ReadingViewModel(get()) }

    viewModel { params ->
        BookEditViewModel(
            BookEditStore(
                bookId = params.getOrNull<Long>(),
                getBook = get(),
                saveBook = get(),
                deleteBook = get(),
            ),
        )
    }
}
