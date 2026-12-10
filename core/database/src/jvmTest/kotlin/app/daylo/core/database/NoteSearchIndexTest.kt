package app.daylo.core.database

import androidx.room3.Room
import app.daylo.core.database.note.NoteEntity
import app.daylo.core.database.note.NoteTagEntity
import app.daylo.core.database.note.TagEntity
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class NoteSearchIndexTest {
    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>().buildDayloDatabase(Dispatchers.IO)
    private val notes = database.noteDao()

    @AfterTest
    fun close() = database.close()

    private suspend fun add(title: String, search: String, pinned: Boolean = false, updatedAt: Long = 1): Long =
        notes.insert(NoteEntity(kind = "note", title = title, body = "", url = "", pinned = pinned, createdAt = 1, updatedAt = updatedAt, searchText = search))

    @Test
    fun findsWordsByTheirStartAndKeepsUpWithChanges() = runTest {
        val soup = add("Lentil soup", "lentil soup recipe food", updatedAt = 2)
        val car = add("Car service", "car service brakes oil")

        assertEquals(listOf(soup), notes.observe("lent*", null).first().map { it.id })
        assertEquals(listOf(soup), notes.observe("SOUP*", null).first().map { it.id }, "case does not matter")
        assertEquals(emptyList(), notes.observe("lentil* car*", null).first(), "every word must match")
        assertEquals(listOf(soup, car), notes.observe(null, null).first().map { it.id })

        notes.update(notes.byId(car)!!.copy(searchText = "car service tyres"))
        assertEquals(emptyList(), notes.observe("brake*", null).first())
        assertEquals(listOf(car), notes.observe("tyre*", null).first().map { it.id })

        notes.delete(soup)
        assertEquals(emptyList(), notes.observe("lent*", null).first())
    }

    @Test
    fun pinnedComeFirstAndTagsFilter() = runTest {
        val old = add("Old", "old", pinned = true, updatedAt = 1)
        val new = add("New", "new", updatedAt = 5)
        notes.insertTag(TagEntity(name = "home"))
        notes.insertNoteTags(listOf(NoteTagEntity(noteId = new, tagId = notes.tagId("home")!!, position = 0)))

        assertEquals(listOf(old, new), notes.observe(null, null).first().map { it.id })
        assertEquals(listOf(new), notes.observe(null, "home").first().map { it.id })
        assertEquals(listOf("home"), notes.observeTagNames().first())

        notes.delete(new)
        notes.deleteUnusedTags()
        assertEquals(emptyList(), notes.observeTagNames().first())
    }

    @Test
    fun arabicWordsAreFound() = runTest {
        val id = add("صيانة السيارة", "صيانه السياره سياره فحص الفرامل فرامل")
        assertEquals(listOf(id), notes.observe("سياره*", null).first().map { it.id })
        assertEquals(listOf(id), notes.observe("فرا*", null).first().map { it.id })
    }
}
