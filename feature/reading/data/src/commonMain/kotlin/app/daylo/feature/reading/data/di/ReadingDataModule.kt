package app.daylo.feature.reading.data.di

import app.daylo.feature.reading.api.ReadingAssistantApi
import app.daylo.feature.reading.api.ReadingToday
import app.daylo.feature.reading.data.api.ReadingAssistantApiImpl
import app.daylo.feature.reading.data.api.ReadingTodayProvider
import app.daylo.feature.reading.data.repository.RoomBookRepository
import app.daylo.feature.reading.domain.repository.BookRepository
import app.daylo.feature.reading.domain.usecase.DeleteBookUseCase
import app.daylo.feature.reading.domain.usecase.FinishBookUseCase
import app.daylo.feature.reading.domain.usecase.GetBookUseCase
import app.daylo.feature.reading.domain.usecase.ObserveBooksUseCase
import app.daylo.feature.reading.domain.usecase.ReadPagesUseCase
import app.daylo.feature.reading.domain.usecase.SaveBookUseCase
import org.koin.dsl.module

val readingDataModule = module {
    single<BookRepository> { RoomBookRepository(get(), get()) }
    factory<ReadingToday> { ReadingTodayProvider(get(), get()) }
    factory<ReadingAssistantApi> { ReadingAssistantApiImpl(get()) }

    factory { ObserveBooksUseCase(get()) }
    factory { GetBookUseCase(get()) }
    factory { SaveBookUseCase(get(), get()) }
    factory { DeleteBookUseCase(get()) }
    factory { ReadPagesUseCase(get()) }
    factory { FinishBookUseCase(get(), get()) }
}
