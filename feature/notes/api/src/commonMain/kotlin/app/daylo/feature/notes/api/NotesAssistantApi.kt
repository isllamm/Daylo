package app.daylo.feature.notes.api

data class NoteSummaryItem(
    val id: Long,
    val isLink: Boolean,
    val title: String,
    val body: String,
    val url: String,
    val tags: List<String>,
)

data class NoteQuickDraft(
    val isLink: Boolean,
    val title: String,
    val body: String,
    val url: String,
    val tags: List<String>,
)

/** Notes capability exposed to the Assistant feature. */
interface NotesAssistantApi {
    suspend fun listTags(): List<String>
    suspend fun search(query: String, tag: String? = null, limit: Int = 10): List<NoteSummaryItem>
    suspend fun createNote(draft: NoteQuickDraft): Long
}
