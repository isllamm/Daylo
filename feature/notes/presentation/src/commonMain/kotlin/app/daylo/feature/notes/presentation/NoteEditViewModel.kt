package app.daylo.feature.notes.presentation

import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.assistant.api.NoteOrganizeResult
import app.daylo.feature.notes.domain.model.NoteDraft
import app.daylo.feature.notes.domain.model.NoteKind
import app.daylo.feature.notes.domain.rules.Links
import app.daylo.feature.notes.domain.rules.Tags
import app.daylo.feature.notes.domain.usecase.DeleteNoteUseCase
import app.daylo.feature.notes.domain.usecase.GetNoteUseCase
import app.daylo.feature.notes.domain.usecase.ObserveNoteOrganizeReadyUseCase
import app.daylo.feature.notes.domain.usecase.ObserveNoteTagsUseCase
import app.daylo.feature.notes.domain.usecase.OrganizeNoteUseCase
import app.daylo.feature.notes.domain.usecase.SaveNoteUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class NoteEditStore(
    private val noteId: Long?,
    startAsLink: Boolean,
    private val getNote: GetNoteUseCase,
    private val saveNote: SaveNoteUseCase,
    private val deleteNote: DeleteNoteUseCase,
    private val observeTags: ObserveNoteTagsUseCase,
    private val observeOrganizeReady: ObserveNoteOrganizeReadyUseCase,
    private val organizeNote: OrganizeNoteUseCase,
) : BaseUdfStore<NoteEditState, NoteEditIntent, NoteEditEffect>(
    NoteEditState(isNew = noteId == null, kind = if (startAsLink) NoteKind.Link else NoteKind.Note),
) {
    private var existingTags: List<String> = emptyList()

    override fun onStart(scope: CoroutineScope) {
        observeOrganizeReady()
            .onEach { ready -> reduce { copy(aiReady = ready) } }
            .launchIn(scope)
        observeTags()
            .onEach { tags -> existingTags = tags }
            .launchIn(scope)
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
            is NoteEditIntent.OrganizeWithAi -> runOrganize(intent.languageTag)
            NoteEditIntent.DismissSummary -> reduce { copy(aiSummary = null) }
            NoteEditIntent.Back -> send(NoteEditEffect.Back)
        }
    }

    private suspend fun runOrganize(languageTag: String) {
        val current = state.value
        if (current.organizing) return
        if (current.title.isBlank() && current.body.isBlank() && current.url.isBlank()) return
        reduce { copy(organizing = true) }
        val result = try {
            organizeNote(
                isLink = current.kind == NoteKind.Link,
                title = current.title,
                body = current.body,
                url = current.url,
                existingTags = existingTags,
                languageTag = languageTag,
            )
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            NoteOrganizeResult.Failed
        } finally {
            reduce { copy(organizing = false) }
        }
        when (result) {
            is NoteOrganizeResult.Success -> {
                val data = result.data
                reduce {
                    val nextTitle = if (title.isBlank() && data.suggestedTitle.isNotBlank()) data.suggestedTitle else title
                    val merged = (Tags.parse(tagsText) + data.suggestedTags)
                        .map { it.trim().lowercase().take(Tags.MAX_LENGTH) }
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .take(Tags.MAX_PER_NOTE)
                    copy(
                        formVersion = formVersion + 1,
                        title = nextTitle,
                        tagsText = Tags.text(merged),
                        aiSummary = data.summary.trim().takeIf { it.isNotEmpty() },
                        errors = emptySet(),
                    )
                }
                send(NoteEditEffect.Organized)
            }
            is NoteOrganizeResult.RateLimited -> send(NoteEditEffect.OrganizeRateLimited)
            NoteOrganizeResult.Offline -> send(NoteEditEffect.OrganizeOffline)
            NoteOrganizeResult.AiDisabled,
            NoteOrganizeResult.MissingApiKey,
            NoteOrganizeResult.Failed,
            -> send(NoteEditEffect.OrganizeFailed)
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
