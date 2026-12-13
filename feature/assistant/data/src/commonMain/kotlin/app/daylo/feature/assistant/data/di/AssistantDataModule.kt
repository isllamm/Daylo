package app.daylo.feature.assistant.data.di

import app.daylo.feature.assistant.api.MedicineExtractor
import app.daylo.feature.assistant.api.NoteOrganizer
import app.daylo.feature.assistant.api.ReceiptScanner
import app.daylo.feature.assistant.data.GeminiAssistantGateway
import app.daylo.feature.assistant.data.GeminiMedicineExtractor
import app.daylo.feature.assistant.data.GeminiNoteOrganizer
import app.daylo.feature.assistant.data.GeminiReceiptScanner
import app.daylo.feature.assistant.data.LocalToolExecutor
import app.daylo.feature.assistant.data.photo.FileKitAssistantPhotoPicker
import app.daylo.feature.assistant.domain.repository.AssistantGateway
import app.daylo.feature.assistant.domain.repository.AssistantPhotoPicker
import app.daylo.feature.assistant.domain.usecase.ConfirmAssistantActionUseCase
import app.daylo.feature.assistant.domain.usecase.ObserveAssistantStatusUseCase
import app.daylo.feature.assistant.domain.usecase.PickAssistantPhotoUseCase
import app.daylo.feature.assistant.domain.usecase.SendAssistantMessageUseCase
import app.daylo.feature.assistant.domain.usecase.SwitchAssistantToLiteUseCase
import org.koin.dsl.module

val assistantDataModule = module {
    single<AssistantPhotoPicker> { FileKitAssistantPhotoPicker() }
    factory<ReceiptScanner> { GeminiReceiptScanner(get(), get()) }
    factory<MedicineExtractor> { GeminiMedicineExtractor(get(), get()) }
    factory<NoteOrganizer> { GeminiNoteOrganizer(get(), get()) }
    factory {
        LocalToolExecutor(
            medicineApi = get(),
            waterToday = get(),
            waterApi = get(),
            expensesToday = get(),
            expensesApi = get(),
            billsApi = get(),
            readingApi = get(),
            notesApi = get(),
            savingsApi = get(),
            workoutApi = get(),
        )
    }
    factory<AssistantGateway> {
        GeminiAssistantGateway(
            configRepository = get(),
            aiClient = get(),
            medicineApi = get(),
            waterToday = get(),
            expensesApi = get(),
            billsApi = get(),
            readingApi = get(),
            notesApi = get(),
            toolExecutor = get(),
            clock = get(),
        )
    }

    factory { ObserveAssistantStatusUseCase(get()) }
    factory { SendAssistantMessageUseCase(get()) }
    factory { ConfirmAssistantActionUseCase(get()) }
    factory { SwitchAssistantToLiteUseCase(get()) }
    factory { PickAssistantPhotoUseCase(get()) }
}
