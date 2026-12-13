package app.daylo.feature.notes.data.api

import app.daylo.feature.notes.api.NoteQuickDraft
import app.daylo.feature.notes.api.NoteSummaryItem
import app.daylo.feature.notes.api.NotesAssistantApi
import app.daylo.feature.notes.domain.model.NoteDraft
import app.daylo.feature.notes.domain.model.NoteKind
import app.daylo.feature.notes.domain.repository.NoteRepository
import app.daylo.feature.notes.domain.rules.Links
import app.daylo.feature.notes.domain.rules.Tags
import kotlinx.coroutines.flow.first

class NotesAssistantApiImpl(private val repository: NoteRepository) : NotesAssistantApi {
    override suspend fun listTags(): List<String> = repository.observeTags().first()

    override suspend fun search(query: String, tag: String?, limit: Int): List<NoteSummaryItem> =
        repository.observeNotes(search = query, tag = tag).first()
            .take(limit.coerceAtLeast(1))
            .map { note ->
                NoteSummaryItem(
                    id = note.id,
                    isLink = note.kind == NoteKind.Link,
                    title = note.title,
                    body = note.body,
                    url = note.url,
                    tags = note.tags,
                )
            }

    override suspend fun createNote(draft: NoteQuickDraft): Long {
        val cleanTags = Tags.parse(draft.tags.joinToString(","))
        val cleanUrl = if (draft.isLink) Links.normalize(draft.url) ?: draft.url.trim() else ""
        val kind = if (draft.isLink && cleanUrl.isNotEmpty()) NoteKind.Link else NoteKind.Note
        return repository.save(
            id = null,
            draft = NoteDraft(
                kind = kind,
                title = draft.title.trim(),
                body = draft.body.trim(),
                url = cleanUrl,
                pinned = false,
                tags = cleanTags,
            ),
        )
    }
}
