package app.daylo.feature.notes.domain.usecase

import app.daylo.feature.assistant.api.NoteOrganizeResult
import app.daylo.feature.assistant.api.NoteOrganizer
import app.daylo.feature.notes.domain.model.Note
import app.daylo.feature.notes.domain.model.NoteDraft
import app.daylo.feature.notes.domain.model.NoteError
import app.daylo.feature.notes.domain.model.NoteKind
import app.daylo.feature.notes.domain.repository.NoteRepository
import app.daylo.feature.notes.domain.rules.Links
import kotlinx.coroutines.flow.Flow

class ObserveNotesUseCase(private val repository: NoteRepository) {
    operator fun invoke(search: String, tag: String?): Flow<List<Note>> = repository.observeNotes(search, tag)
}

class ObserveNoteTagsUseCase(private val repository: NoteRepository) {
    operator fun invoke(): Flow<List<String>> = repository.observeTags()
}

class GetNoteUseCase(private val repository: NoteRepository) {
    suspend operator fun invoke(id: Long): Note? = repository.note(id)
}

class SaveNoteUseCase(private val repository: NoteRepository) {
    fun check(draft: NoteDraft): Set<NoteError> = buildSet {
        when (draft.kind) {
            NoteKind.Link -> if (Links.normalize(draft.url) == null) add(NoteError.LinkMissing)
            NoteKind.Note -> if (draft.title.isBlank() && draft.body.isBlank()) add(NoteError.Empty)
        }
    }

    /** Saves and returns the note's id, or the errors to fix. */
    suspend operator fun invoke(id: Long?, draft: NoteDraft): Result {
        val errors = check(draft)
        if (errors.isNotEmpty()) return Result.Invalid(errors)
        val clean = draft.copy(
            title = draft.title.trim(),
            body = draft.body.trim(),
            url = if (draft.kind == NoteKind.Link) Links.normalize(draft.url).orEmpty() else "",
        )
        return Result.Saved(repository.save(id, clean))
    }

    sealed interface Result {
        data class Saved(val id: Long) : Result
        data class Invalid(val errors: Set<NoteError>) : Result
    }
}

class ToggleNotePinnedUseCase(private val repository: NoteRepository) {
    suspend operator fun invoke(id: Long, pinned: Boolean) = repository.setPinned(id, pinned)
}

class DeleteNoteUseCase(private val repository: NoteRepository) {
    suspend operator fun invoke(id: Long) = repository.delete(id)
}

/**
 * Text shared from another app, such as a browser. A web address becomes a link (once: sharing it again
 * opens the one already saved); anything else becomes a note. Returns the note's id and whether it is new.
 */
class ReceiveShareUseCase(private val repository: NoteRepository) {
    data class Received(val noteId: Long, val isNew: Boolean)

    suspend operator fun invoke(text: String, subject: String?): Received? {
        val cleanText = text.trim()
        val cleanSubject = subject?.trim().orEmpty()
        if (cleanText.isEmpty() && cleanSubject.isEmpty()) return null
        val url = Links.find(cleanText)?.let { Links.normalize(it) }
        if (url == null) {
            val draft = NoteDraft(NoteKind.Note, cleanSubject.take(TITLE_MAX), cleanText, "", pinned = false, tags = emptyList())
            return Received(repository.save(null, draft), isNew = true)
        }
        repository.noteWithUrl(url)?.let { return Received(it.id, isNew = false) }
        // Some apps share "Page title https://…", others put the title in the subject.
        val textTitle = cleanText.replace(url, "").replace(Links.find(cleanText).orEmpty(), "").trim()
        val title = cleanSubject.ifEmpty { textTitle }.ifEmpty { Links.host(url) }.take(TITLE_MAX)
        val draft = NoteDraft(NoteKind.Link, title, "", url, pinned = false, tags = emptyList())
        return Received(repository.save(null, draft), isNew = true)
    }

    private companion object {
        const val TITLE_MAX = 200
    }
}

class ObserveNoteOrganizeReadyUseCase(private val organizer: NoteOrganizer) {
    operator fun invoke(): Flow<Boolean> = organizer.observeReady()
}

class OrganizeNoteUseCase(private val organizer: NoteOrganizer) {
    suspend operator fun invoke(
        isLink: Boolean,
        title: String,
        body: String,
        url: String,
        existingTags: List<String>,
        languageTag: String,
    ): NoteOrganizeResult = organizer.organize(isLink, title, body, url, existingTags, languageTag)
}
