package app.daylo.feature.notes

import app.daylo.feature.notes.domain.Links
import app.daylo.feature.notes.domain.Note
import app.daylo.feature.notes.domain.NoteDraft
import app.daylo.feature.notes.domain.NoteError
import app.daylo.feature.notes.domain.NoteKind
import app.daylo.feature.notes.domain.NoteRepository
import app.daylo.feature.notes.domain.NoteSearch
import app.daylo.feature.notes.domain.ReceiveShare
import app.daylo.feature.notes.domain.SaveNote
import app.daylo.feature.notes.domain.Tags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.time.Instant

class NotesDomainTest {
    private val repository = MemoryNotes()

    @Test
    fun searchWordsAreCleanedTheSameWayAsNotes() {
        assertEquals("lent* soup*", NoteSearch.query("  Lent, SOUP! "))
        assertEquals("سياره*", NoteSearch.query("سيارة"))
        assertEquals("سياره*", NoteSearch.query("السيارة"))
        assertEquals("اسم* 3*", NoteSearch.query("أسمٌ ٣"))
        assertNull(NoteSearch.query(" ,.!? "))
        // Words that would be search commands are just words.
        assertEquals("or* not* near*", NoteSearch.query("OR NOT NEAR"))
    }

    @Test
    fun notesAreStoredWithAndWithoutTheArabicArticle() {
        val text = NoteSearch.indexText("صيانة السيارة", "والفرامل", "https://www.example.com/a", listOf("home"))
        val words = text.split(' ')
        assertTrue("السياره" in words && "سياره" in words, text)
        assertTrue("فرامل" in words, text)
        assertTrue("example" in words && "home" in words, text)
        // Every word of a query made from the note's own text is found in it.
        NoteSearch.query("سيارة الفرامل")!!.split(' ').forEach { word -> assertTrue(words.any { it.startsWith(word.removeSuffix("*")) }, word) }
    }

    @Test
    fun linksAreFoundInSharedText() {
        assertEquals("https://kotlinlang.org/docs/x", Links.find("Read this: https://kotlinlang.org/docs/x."))
        assertEquals("https://en.wikipedia.org/wiki/Kotlin_(language)", Links.find("(see https://en.wikipedia.org/wiki/Kotlin_(language))."))
        assertNull(Links.find("no link here"))
        assertEquals("https://example.com/page", Links.normalize(" example.com/page "))
        assertEquals("http://example.com", Links.normalize("http://example.com"))
        assertNull(Links.normalize("not a link"))
        assertNull(Links.normalize("hello"))
        assertEquals("kotlinlang.org", Links.host("https://www.KotlinLang.org:443/docs?x=1"))
    }

    @Test
    fun tagsAreSplitAndCleaned() {
        assertEquals(listOf("kmp", "home", "food"), Tags.parse("KMP, home #food  kmp"))
        assertEquals(listOf("عمل", "بيت"), Tags.parse("عمل، بيت"))
        assertEquals(emptyList(), Tags.parse(" , # "))
        assertEquals(Tags.MAX_PER_NOTE, Tags.parse((1..20).joinToString(",") { "t$it" }).size)
    }

    @Test
    fun aNoteNeedsTextAndALinkNeedsAnAddress() = runTest {
        val save = SaveNote(repository)
        assertEquals(SaveNote.Result.Invalid(setOf(NoteError.Empty)), save(null, draft(NoteKind.Note, title = " ", body = "")))
        assertEquals(SaveNote.Result.Invalid(setOf(NoteError.LinkMissing)), save(null, draft(NoteKind.Link, url = "nope")))
        val saved = save(null, draft(NoteKind.Link, title = " Docs ", url = "kotlinlang.org")) as SaveNote.Result.Saved
        val note = repository.notes.getValue(saved.id)
        assertEquals("https://kotlinlang.org", note.url)
        assertEquals("Docs", note.title)
        // A plain note never keeps a web address.
        val plain = save(null, draft(NoteKind.Note, title = "Shopping", url = "https://x.com")) as SaveNote.Result.Saved
        assertEquals("", repository.notes.getValue(plain.id).url)
    }

    @Test
    fun aSharedPageBecomesALinkOnlyOnce() = runTest {
        val receive = ReceiveShare(repository)
        val first = receive("https://kotlinlang.org/docs/nav3", subject = "Navigation 3 | Kotlin")!!
        assertTrue(first.isNew)
        val note = repository.notes.getValue(first.noteId)
        assertEquals(NoteKind.Link, note.kind)
        assertEquals("Navigation 3 | Kotlin", note.title)

        val again = receive("Look: https://kotlinlang.org/docs/nav3", subject = null)!!
        assertEquals(first.noteId, again.noteId)
        assertEquals(false, again.isNew)
    }

    @Test
    fun sharedTextWithoutATitleUsesTheTextOrTheSite() = runTest {
        val receive = ReceiveShare(repository)
        val titled = receive("Lentil soup https://example.com/soup", subject = "")!!
        assertEquals("Lentil soup", repository.notes.getValue(titled.noteId).title)
        val bare = receive("https://www.example.org/x", subject = null)!!
        assertEquals("example.org", repository.notes.getValue(bare.noteId).title)
        val text = receive("Buy milk and bread", subject = "List")!!
        assertEquals(NoteKind.Note, repository.notes.getValue(text.noteId).kind)
        assertEquals("Buy milk and bread", repository.notes.getValue(text.noteId).body)
        assertNull(receive(" ", subject = " "))
    }

    private fun draft(kind: NoteKind, title: String = "", body: String = "", url: String = "") =
        NoteDraft(kind, title, body, url, pinned = false, tags = emptyList())

    private class MemoryNotes : NoteRepository {
        val notes = linkedMapOf<Long, Note>()
        private var nextId = 1L

        override fun observeNotes(search: String, tag: String?): Flow<List<Note>> = emptyFlow()
        override fun observeTags(): Flow<List<String>> = emptyFlow()
        override suspend fun note(id: Long): Note? = notes[id]
        override suspend fun noteWithUrl(url: String): Note? = notes.values.firstOrNull { it.url == url }
        override suspend fun save(id: Long?, draft: NoteDraft): Long {
            val noteId = id ?: nextId++
            notes[noteId] = Note(noteId, draft.kind, draft.title, draft.body, draft.url, draft.pinned, draft.tags, Instant.fromEpochMilliseconds(0))
            return noteId
        }
        override suspend fun setPinned(id: Long, pinned: Boolean) = Unit
        override suspend fun delete(id: Long) {
            notes.remove(id)
        }
    }
}
