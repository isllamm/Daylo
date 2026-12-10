package app.daylo.feature.notes.data

import androidx.room3.withWriteTransaction
import app.daylo.core.common.AppClock
import app.daylo.core.database.AppDatabase
import app.daylo.core.database.note.NoteDao
import app.daylo.core.database.note.NoteEntity
import app.daylo.core.database.note.NoteTagEntity
import app.daylo.core.database.note.TagEntity
import app.daylo.feature.notes.domain.Note
import app.daylo.feature.notes.domain.NoteDraft
import app.daylo.feature.notes.domain.NoteKind
import app.daylo.feature.notes.domain.NoteRepository
import app.daylo.feature.notes.domain.NoteSearch
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class RoomNoteRepository(
    private val database: AppDatabase,
    private val notes: NoteDao,
    private val clock: AppClock,
) : NoteRepository {
    override fun observeNotes(search: String, tag: String?): Flow<List<Note>> =
        combine(notes.observe(NoteSearch.query(search), tag), notes.observeNoteTags()) { rows, tagRows ->
            val tagsByNote = tagRows.groupBy({ it.noteId }, { it.name })
            rows.map { it.toNote(tagsByNote[it.id].orEmpty()) }
        }

    override fun observeTags(): Flow<List<String>> = notes.observeTagNames()

    override suspend fun note(id: Long): Note? = notes.byId(id)?.toNote(notes.tagsOf(id))

    override suspend fun noteWithUrl(url: String): Note? = notes.byUrl(url)?.let { it.toNote(notes.tagsOf(it.id)) }

    override suspend fun save(id: Long?, draft: NoteDraft): Long = database.withWriteTransaction {
        val now = clock.now().toEpochMilliseconds()
        val existing = id?.let { notes.byId(it) }
        val row = NoteEntity(
            id = existing?.id ?: 0,
            kind = draft.kind.code,
            title = draft.title,
            body = draft.body,
            url = draft.url,
            pinned = draft.pinned,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            searchText = NoteSearch.indexText(draft.title, draft.body, draft.url, draft.tags),
        )
        val noteId = if (existing == null) {
            notes.insert(row)
        } else {
            notes.update(row)
            row.id
        }
        notes.clearTags(noteId)
        val links = draft.tags.mapIndexed { position, name ->
            notes.insertTag(TagEntity(name = name))
            NoteTagEntity(noteId = noteId, tagId = notes.tagId(name)!!, position = position)
        }
        notes.insertNoteTags(links)
        notes.deleteUnusedTags()
        noteId
    }

    override suspend fun setPinned(id: Long, pinned: Boolean) = notes.setPinned(id, pinned)

    override suspend fun delete(id: Long) = database.withWriteTransaction<Unit> {
        notes.delete(id)
        notes.deleteUnusedTags()
    }
}

private val NoteKind.code: String get() = if (this == NoteKind.Link) "link" else "note"

private fun NoteEntity.toNote(tags: List<String>) = Note(
    id = id,
    kind = if (kind == "link") NoteKind.Link else NoteKind.Note,
    title = title,
    body = body,
    url = url,
    pinned = pinned,
    tags = tags,
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
)
