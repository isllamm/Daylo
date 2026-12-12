package app.daylo.feature.notes.domain.model

import app.daylo.feature.notes.domain.rules.Links
import kotlin.time.Instant

enum class NoteKind { Note, Link }

data class Note(
    val id: Long,
    val kind: NoteKind,
    val title: String,
    val body: String,
    /** Empty for plain notes. */
    val url: String,
    val pinned: Boolean,
    /** Lower case, in the order they were written. */
    val tags: List<String>,
    val updatedAt: Instant,
) {
    /** "kotlinlang.org" for a link. */
    val host: String get() = Links.host(url)
}

data class NoteDraft(
    val kind: NoteKind,
    val title: String,
    val body: String,
    val url: String,
    val pinned: Boolean,
    val tags: List<String>,
)

enum class NoteError { Empty, LinkMissing }
