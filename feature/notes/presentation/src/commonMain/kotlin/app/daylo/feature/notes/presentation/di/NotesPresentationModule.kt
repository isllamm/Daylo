package app.daylo.feature.notes.presentation.di

import app.daylo.feature.notes.presentation.NoteEditStore
import app.daylo.feature.notes.presentation.NoteEditViewModel
import app.daylo.feature.notes.presentation.NotesStore
import app.daylo.feature.notes.presentation.NotesViewModel
import app.daylo.feature.notes.presentation.ShareStore
import app.daylo.feature.notes.presentation.ShareViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val notesPresentationModule = module {
    factory { NotesStore(get(), get(), get()) }
    viewModel { NotesViewModel(get()) }

    viewModel { params ->
        NoteEditViewModel(
            NoteEditStore(
                noteId = params.getOrNull<Long>(),
                startAsLink = params.get<Boolean>(),
                getNote = get(),
                saveNote = get(),
                deleteNote = get(),
                observeTags = get(),
                observeOrganizeReady = get(),
                organizeNote = get(),
            ),
        )
    }

    factory { ShareStore(get()) }
    viewModel { ShareViewModel(get()) }
}
