package app.daylo.feature.notes.presentation

import androidx.lifecycle.viewModelScope
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.notes.domain.Links
import app.daylo.feature.notes.domain.NoteDraft
import app.daylo.feature.notes.domain.NoteError
import app.daylo.feature.notes.domain.NoteKind
import app.daylo.feature.notes.domain.NoteRepository
import app.daylo.feature.notes.domain.SaveNote
import app.daylo.feature.notes.domain.Tags
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.launch

data class NoteEditState(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    /** Changes when a saved note loads, so the text boxes refill. */
    val formVersion: Int = 0,
    val kind: NoteKind = NoteKind.Note,
    val title: String = "",
    val body: String = "",
    val url: String = "",
    val tagsText: String = "",
    val pinned: Boolean = false,
    /** The saved link, for "Open link"; empty until the note is saved as a link. */
    val savedUrl: String = "",
    val errors: Set<NoteError> = emptySet(),
    val saving: Boolean = false,
    val confirmDelete: Boolean = false,
)

sealed interface NoteEditIntent {
    data class Kind(val kind: NoteKind) : NoteEditIntent
    data class Title(val text: String) : NoteEditIntent
    data class Body(val text: String) : NoteEditIntent
    data class Url(val text: String) : NoteEditIntent
    data class TagsText(val text: String) : NoteEditIntent
    data class Pinned(val on: Boolean) : NoteEditIntent
    data object Save : NoteEditIntent
    data object OpenLink : NoteEditIntent
    data object Delete : NoteEditIntent
    data object ConfirmDelete : NoteEditIntent
    data object CancelDelete : NoteEditIntent
    data object Back : NoteEditIntent
}

sealed interface NoteEditEffect {
    data object Saved : NoteEditEffect
    data object Deleted : NoteEditEffect
    data class OpenUrl(val url: String) : NoteEditEffect
    data object Back : NoteEditEffect
}

@AssistedInject
class NoteEditViewModel(
    @Assisted private val noteId: Long?,
    @Assisted startAsLink: Boolean,
    private val repository: NoteRepository,
    private val saveNote: SaveNote,
) : MviViewModel<NoteEditState, NoteEditIntent, NoteEditEffect>(
    NoteEditState(isNew = noteId == null, kind = if (startAsLink) NoteKind.Link else NoteKind.Note),
) {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class, binding = binding<ManualViewModelAssistedFactory>())
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(noteId: Long?, startAsLink: Boolean): NoteEditViewModel
    }

    init {
        if (noteId == null) reduce { copy(loading = false) } else viewModelScope.launch { load(noteId) }
    }

    private suspend fun load(id: Long) {
        val note = repository.note(id)
        reduce {
            if (note == null) {
                copy(loading = false, isNew = true)
            } else {
                copy(
                    loading = false,
                    formVersion = formVersion + 1,
                    kind = note.kind,
                    title = note.title,
                    body = note.body,
                    url = note.url,
                    tagsText = Tags.text(note.tags),
                    pinned = note.pinned,
                    savedUrl = note.url,
                )
            }
        }
    }

    override suspend fun handle(intent: NoteEditIntent) {
        when (intent) {
            is NoteEditIntent.Kind -> edit { copy(kind = intent.kind) }
            is NoteEditIntent.Title -> edit { copy(title = intent.text) }
            is NoteEditIntent.Body -> edit { copy(body = intent.text) }
            is NoteEditIntent.Url -> edit { copy(url = intent.text) }
            is NoteEditIntent.TagsText -> reduce { copy(tagsText = intent.text) }
            is NoteEditIntent.Pinned -> reduce { copy(pinned = intent.on) }
            NoteEditIntent.Save -> save()
            NoteEditIntent.OpenLink -> {
                val url = Links.normalize(state.value.url) ?: state.value.savedUrl.takeIf { it.isNotEmpty() } ?: return
                send(NoteEditEffect.OpenUrl(url))
            }
            NoteEditIntent.Delete -> reduce { copy(confirmDelete = true) }
            NoteEditIntent.CancelDelete -> reduce { copy(confirmDelete = false) }
            NoteEditIntent.ConfirmDelete -> {
                if (noteId == null) return
                repository.delete(noteId)
                send(NoteEditEffect.Deleted)
            }
            NoteEditIntent.Back -> send(NoteEditEffect.Back)
        }
    }

    /** Once errors show, they update as you type, so they go away when fixed. */
    private fun edit(change: NoteEditState.() -> NoteEditState) = reduce {
        val next = change()
        if (next.errors.isEmpty()) next else next.copy(errors = saveNote.check(next.draft()))
    }

    private suspend fun save() {
        val current = state.value
        if (current.saving || current.loading) return
        reduce { copy(saving = true) }
        when (val result = saveNote(noteId, current.draft())) {
            is SaveNote.Result.Saved -> {
                reduce { copy(saving = false, errors = emptySet()) }
                send(NoteEditEffect.Saved)
            }
            is SaveNote.Result.Invalid -> reduce { copy(saving = false, errors = result.errors) }
        }
    }
}

private fun NoteEditState.draft() = NoteDraft(kind, title, body, url, pinned, Tags.parse(tagsText))
