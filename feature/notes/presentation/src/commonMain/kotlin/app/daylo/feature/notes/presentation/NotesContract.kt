package app.daylo.feature.notes.presentation

import app.daylo.feature.notes.domain.model.Note
import app.daylo.feature.notes.domain.model.NoteError
import app.daylo.feature.notes.domain.model.NoteKind

data class NotesState(
    val loading: Boolean = true,
    val notes: List<Note> = emptyList(),
    /** Every tag in use, for the chips. */
    val tags: List<String> = emptyList(),
    /** The chosen tag chip; null is "All". */
    val tag: String? = null,
    /** The search the list was made for. */
    val search: String = "",
    /** Note currently showing an inline delete confirmation card. */
    val confirmDeleteId: Long? = null,
) {
    /** True when nothing is saved at all, not just nothing found. */
    val nothingSaved: Boolean get() = !loading && notes.isEmpty() && search.isBlank() && tag == null
}

sealed interface NotesIntent {
    data class Search(val text: String) : NotesIntent
    data class ChooseTag(val tag: String?) : NotesIntent
    data class Open(val noteId: Long) : NotesIntent
    data class Add(val kind: NoteKind) : NotesIntent
    data class RequestDelete(val noteId: Long) : NotesIntent
    data object CancelDelete : NotesIntent
    data class ConfirmDelete(val noteId: Long) : NotesIntent
}

sealed interface NotesEffect {
    data class Open(val noteId: Long) : NotesEffect
    data class Add(val kind: NoteKind) : NotesEffect
    data object Deleted : NotesEffect
}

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
    val aiReady: Boolean = false,
    val organizing: Boolean = false,
    val aiSummary: String? = null,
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
    data class OrganizeWithAi(val languageTag: String) : NoteEditIntent
    data object DismissSummary : NoteEditIntent
    data object Back : NoteEditIntent
}

sealed interface NoteEditEffect {
    data object Saved : NoteEditEffect
    data object Deleted : NoteEditEffect
    data class OpenUrl(val url: String) : NoteEditEffect
    data object Organized : NoteEditEffect
    data object OrganizeRateLimited : NoteEditEffect
    data object OrganizeOffline : NoteEditEffect
    data object OrganizeFailed : NoteEditEffect
    data object Back : NoteEditEffect
}

/** Receives text shared to Daylo from another app. The app shell shows the result. */
data class ShareState(val working: Boolean = false)

sealed interface ShareIntent {
    data class Receive(val text: String, val subject: String?) : ShareIntent
}

sealed interface ShareEffect {
    /** [isNew] is false when the same link was saved before. */
    data class Saved(val noteId: Long, val isNew: Boolean) : ShareEffect
}
