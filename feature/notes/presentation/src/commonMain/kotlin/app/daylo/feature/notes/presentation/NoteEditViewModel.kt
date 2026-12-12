package app.daylo.feature.notes.presentation

import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.notes.domain.model.NoteDraft
import app.daylo.feature.notes.domain.model.NoteKind
import app.daylo.feature.notes.domain.rules.Links
import app.daylo.feature.notes.domain.rules.Tags
import app.daylo.feature.notes.domain.usecase.DeleteNoteUseCase
import app.daylo.feature.notes.domain.usecase.GetNoteUseCase
import app.daylo.feature.notes.domain.usecase.SaveNoteUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class NoteEditStore(
    private val noteId: Long?,
    startAsLink: Boolean,
    private val getNote: GetNoteUseCase,
    private val saveNote: SaveNoteUseCase,
    private val deleteNote: DeleteNoteUseCase,
) : BaseUdfStore<NoteEditState, NoteEditIntent, NoteEditEffect>(
    NoteEditState(isNew = noteId == null, kind = if (startAsLink) NoteKind.Link else NoteKind.Note),
) {
    override fun onStart(scope: CoroutineScope) {
        if (noteId == null) reduce { copy(loading = false) } else scope.launch { load(noteId) }
    }

    private suspend fun load(id: Long) {
        val note = getNote(id)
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
                deleteNote(noteId)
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
            is SaveNoteUseCase.Result.Saved -> {
                reduce { copy(saving = false, errors = emptySet()) }
                send(NoteEditEffect.Saved)
            }
            is SaveNoteUseCase.Result.Invalid -> reduce { copy(saving = false, errors = result.errors) }
        }
    }
}

class NoteEditViewModel(store: NoteEditStore) :
    UdfViewModel<NoteEditState, NoteEditIntent, NoteEditEffect>(store)

private fun NoteEditState.draft() = NoteDraft(kind, title, body, url, pinned, Tags.parse(tagsText))
