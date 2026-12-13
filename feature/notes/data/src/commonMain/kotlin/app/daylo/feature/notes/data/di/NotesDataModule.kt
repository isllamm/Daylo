package app.daylo.feature.notes.data.di

import app.daylo.feature.notes.api.NotesAssistantApi
import app.daylo.feature.notes.data.api.NotesAssistantApiImpl
import app.daylo.feature.notes.data.repository.RoomNoteRepository
import app.daylo.feature.notes.domain.repository.NoteRepository
import app.daylo.feature.notes.domain.usecase.DeleteNoteUseCase
import app.daylo.feature.notes.domain.usecase.GetNoteUseCase
import app.daylo.feature.notes.domain.usecase.ObserveNoteOrganizeReadyUseCase
import app.daylo.feature.notes.domain.usecase.ObserveNoteTagsUseCase
import app.daylo.feature.notes.domain.usecase.ObserveNotesUseCase
import app.daylo.feature.notes.domain.usecase.OrganizeNoteUseCase
import app.daylo.feature.notes.domain.usecase.ReceiveShareUseCase
import app.daylo.feature.notes.domain.usecase.SaveNoteUseCase
import app.daylo.feature.notes.domain.usecase.ToggleNotePinnedUseCase
import org.koin.dsl.module

val notesDataModule = module {
    single<NoteRepository> { RoomNoteRepository(get(), get(), get()) }
    factory<NotesAssistantApi> { NotesAssistantApiImpl(get()) }

    factory { ObserveNotesUseCase(get()) }
    factory { ObserveNoteTagsUseCase(get()) }
    factory { GetNoteUseCase(get()) }
    factory { SaveNoteUseCase(get()) }
    factory { ToggleNotePinnedUseCase(get()) }
    factory { DeleteNoteUseCase(get()) }
    factory { ReceiveShareUseCase(get()) }
    factory { ObserveNoteOrganizeReadyUseCase(get()) }
    factory { OrganizeNoteUseCase(get()) }
}
