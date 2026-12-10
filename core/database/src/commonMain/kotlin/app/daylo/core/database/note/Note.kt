package app.daylo.core.database.note

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Fts4
import androidx.room3.FtsOptions
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/**
 * A note or a saved link. [kind] is "note" or "link"; [url] is empty for notes. Times are epoch milliseconds.
 * [searchText] is the words of the title, text, link and tags, cleaned up for searching
 * (for example Arabic "السيارة" is also stored as "سياره"), written by the notes feature.
 */
@Entity(tableName = "note", indices = [Index(value = ["updatedAt"]), Index(value = ["url"])])
@Serializable
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val title: String,
    val body: String,
    val url: String,
    val pinned: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val searchText: String = "",
)

/**
 * Full-text index of [NoteEntity.searchText], so a search across thousands of notes stays fast.
 * Room keeps it in step with the note table by itself (also during a restore).
 */
@Fts4(contentEntity = NoteEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "note_fts")
data class NoteFtsEntity(
    val searchText: String,
)

/** A tag name, lower case, used by one or more notes. */
@Entity(tableName = "tag", indices = [Index(value = ["name"], unique = true)])
@Serializable
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

/** Which tags a note has; [position] keeps the order they were written in. */
@Entity(
    tableName = "note_tag",
    primaryKeys = ["noteId", "tagId"],
    foreignKeys = [
        ForeignKey(entity = NoteEntity::class, parentColumns = ["id"], childColumns = ["noteId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = TagEntity::class, parentColumns = ["id"], childColumns = ["tagId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["tagId"])],
)
@Serializable
data class NoteTagEntity(
    val noteId: Long,
    val tagId: Long,
    val position: Int,
)

data class NoteTagName(val noteId: Long, val name: String)

@Dao
interface NoteDao {
    /** [match] is a full-text query (null: every note); [tag] keeps only notes with that tag. Pinned first, then newest. */
    @Query(
        """
        SELECT * FROM note
        WHERE (:match IS NULL OR id IN (SELECT docid FROM note_fts WHERE note_fts MATCH :match))
          AND (:tag IS NULL OR id IN (SELECT nt.noteId FROM note_tag nt JOIN tag t ON t.id = nt.tagId WHERE t.name = :tag))
        ORDER BY pinned DESC, updatedAt DESC, id DESC
        """,
    )
    fun observe(match: String?, tag: String?): Flow<List<NoteEntity>>

    @Query("SELECT nt.noteId AS noteId, t.name AS name FROM note_tag nt JOIN tag t ON t.id = nt.tagId ORDER BY nt.noteId, nt.position")
    fun observeNoteTags(): Flow<List<NoteTagName>>

    @Query("SELECT name FROM tag WHERE id IN (SELECT tagId FROM note_tag) ORDER BY name")
    fun observeTagNames(): Flow<List<String>>

    @Query("SELECT * FROM note WHERE id = :id")
    suspend fun byId(id: Long): NoteEntity?

    @Query("SELECT * FROM note WHERE url = :url AND url != '' ORDER BY id LIMIT 1")
    suspend fun byUrl(url: String): NoteEntity?

    @Query("SELECT t.name FROM note_tag nt JOIN tag t ON t.id = nt.tagId WHERE nt.noteId = :noteId ORDER BY nt.position")
    suspend fun tagsOf(noteId: Long): List<String>

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    /** Pinning does not count as an edit, so the note keeps its place among the others. */
    @Query("UPDATE note SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM note WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Query("SELECT id FROM tag WHERE name = :name")
    suspend fun tagId(name: String): Long?

    @Query("DELETE FROM note_tag WHERE noteId = :noteId")
    suspend fun clearTags(noteId: Long)

    @Insert
    suspend fun insertNoteTags(links: List<NoteTagEntity>)

    @Query("DELETE FROM tag WHERE id NOT IN (SELECT tagId FROM note_tag)")
    suspend fun deleteUnusedTags()
}
