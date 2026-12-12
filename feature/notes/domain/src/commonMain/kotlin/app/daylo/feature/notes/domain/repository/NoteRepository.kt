package app.daylo.feature.notes.domain.repository

import app.daylo.feature.notes.domain.model.Note
import app.daylo.feature.notes.domain.model.NoteDraft
import kotlinx.coroutines.flow.Flow

interface NoteRepository {
    /** Pinned first, then the newest. [search] is words to find; [tag] keeps only notes with that tag. */
    fun observeNotes(search: String, tag: String?): Flow<List<Note>>

    /** Every tag in use, A to Z. */
    fun observeTags(): Flow<List<String>>

    suspend fun note(id: Long): Note?

    /** The note saved with this exact link, if any. */
    suspend fun noteWithUrl(url: String): Note?

    /** Adds ([id] null) or updates a note with its tags. Returns its id. */
    suspend fun save(id: Long?, draft: NoteDraft): Long

    suspend fun setPinned(id: Long, pinned: Boolean)

    suspend fun delete(id: Long)
}
