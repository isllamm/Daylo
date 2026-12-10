package app.daylo.feature.notes.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.notes.domain.Note
import app.daylo.feature.notes.domain.NoteKind
import app.daylo.feature.notes.domain.NoteRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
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

data class NotesState(
    val loading: Boolean = true,
    val notes: List<Note> = emptyList(),
    /** Every tag in use, for the chips. */
    val tags: List<String> = emptyList(),
    /** The chosen tag chip; null is "All". */
    val tag: String? = null,
    /** The search the list was made for. */
    val search: String = "",
) {
    /** True when nothing is saved at all, not just nothing found. */
    val nothingSaved: Boolean get() = !loading && notes.isEmpty() && search.isBlank() && tag == null
}

sealed interface NotesIntent {
    data class Search(val text: String) : NotesIntent
    data class ChooseTag(val tag: String?) : NotesIntent
    data class Open(val noteId: Long) : NotesIntent
    data class Add(val kind: NoteKind) : NotesIntent
}

sealed interface NotesEffect {
    data class Open(val noteId: Long) : NotesEffect
    data class Add(val kind: NoteKind) : NotesEffect
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class NotesViewModel(
    private val repository: NoteRepository,
) : MviViewModel<NotesState, NotesIntent, NotesEffect>(NotesState()) {
    private val search = MutableStateFlow("")
    private val tag = MutableStateFlow<String?>(null)

    init {
        // Typing waits a moment before searching; clearing the box shows everything at once.
        val typed = search.debounce { if (it.isBlank()) 0L else SEARCH_DELAY_MS }
        combine(typed, tag) { text, chosen -> text.trim() to chosen }
            .distinctUntilChanged()
            .flatMapLatest { (text, chosen) -> repository.observeNotes(text, chosen).map { Triple(text, chosen, it) } }
            .onEach { (text, chosen, notes) -> reduce { copy(loading = false, notes = notes, search = text, tag = chosen) } }
            .launchIn(viewModelScope)

        repository.observeTags()
            .onEach { tags ->
                // A tag that is no longer used can't stay chosen.
                if (tag.value != null && tag.value !in tags) tag.value = null
                reduce { copy(tags = tags) }
            }
            .launchIn(viewModelScope)
    }

    override suspend fun handle(intent: NotesIntent) {
        when (intent) {
            is NotesIntent.Search -> search.value = intent.text
            is NotesIntent.ChooseTag -> tag.value = intent.tag
            is NotesIntent.Open -> send(NotesEffect.Open(intent.noteId))
            is NotesIntent.Add -> send(NotesEffect.Add(intent.kind))
        }
    }

    private companion object {
        const val SEARCH_DELAY_MS = 150L
    }
}
