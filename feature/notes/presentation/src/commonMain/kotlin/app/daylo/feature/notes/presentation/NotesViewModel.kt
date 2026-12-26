package app.daylo.feature.notes.presentation

import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.notes.domain.usecase.DeleteNoteUseCase
import app.daylo.feature.notes.domain.usecase.ObserveNoteTagsUseCase
import app.daylo.feature.notes.domain.usecase.ObserveNotesUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class NotesStore(
    private val observeNotes: ObserveNotesUseCase,
    private val observeTags: ObserveNoteTagsUseCase,
    private val deleteNote: DeleteNoteUseCase,
) : BaseUdfStore<NotesState, NotesIntent, NotesEffect>(NotesState()) {

    private val search = MutableStateFlow("")
    private val tag = MutableStateFlow<String?>(null)

    override fun onStart(scope: CoroutineScope) {
        // Typing waits a moment before searching; clearing the box shows everything at once.
        val typed = search.debounce { if (it.isBlank()) 0L else SEARCH_DELAY_MS }
        combine(typed, tag) { text, chosen -> text.trim() to chosen }
            .distinctUntilChanged()
            .flatMapLatest { (text, chosen) -> observeNotes(text, chosen).map { Triple(text, chosen, it) } }
            .onEach { (text, chosen, notes) ->
                reduce {
                    val stillExists = confirmDeleteId != null && notes.any { it.id == confirmDeleteId }
                    copy(
                        loading = false,
                        notes = notes,
                        search = text,
                        tag = chosen,
                        confirmDeleteId = if (stillExists) confirmDeleteId else null,
                    )
                }
            }
            .launchIn(scope)

        observeTags()
            .onEach { tags ->
                // A tag that is no longer used can't stay chosen.
                if (tag.value != null && tag.value !in tags) tag.value = null
                reduce { copy(tags = tags) }
            }
            .launchIn(scope)
    }

    override suspend fun handle(intent: NotesIntent) {
        when (intent) {
            is NotesIntent.Search -> search.value = intent.text
            is NotesIntent.ChooseTag -> tag.value = intent.tag
            is NotesIntent.Open -> send(NotesEffect.Open(intent.noteId))
            is NotesIntent.Add -> send(NotesEffect.Add(intent.kind))
            is NotesIntent.RequestDelete -> reduce { copy(confirmDeleteId = intent.noteId) }
            NotesIntent.CancelDelete -> reduce { copy(confirmDeleteId = null) }
            is NotesIntent.ConfirmDelete -> {
                deleteNote(intent.noteId)
                reduce { copy(confirmDeleteId = null) }
                send(NotesEffect.Deleted)
            }
        }
    }

    private companion object {
        const val SEARCH_DELAY_MS = 150L
    }
}

class NotesViewModel(store: NotesStore) :
    UdfViewModel<NotesState, NotesIntent, NotesEffect>(store)
