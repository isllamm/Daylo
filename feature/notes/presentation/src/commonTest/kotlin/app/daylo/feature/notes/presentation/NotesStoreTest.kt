package app.daylo.feature.notes.presentation

import app.daylo.core.testing.runStoreTest
import app.daylo.feature.notes.domain.model.Note
import app.daylo.feature.notes.domain.model.NoteDraft
import app.daylo.feature.notes.domain.model.NoteKind
import app.daylo.feature.notes.domain.repository.NoteRepository
import app.daylo.feature.notes.domain.usecase.ObserveNoteTagsUseCase
import app.daylo.feature.notes.domain.usecase.ObserveNotesUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.advanceTimeBy

class NotesStoreTest {
    private val repository = FilteringNotes(
        listOf(
            note(1, "Lentil soup", listOf("food")),
            note(2, "Car service", listOf("home")),
            note(3, "Navigation 3", emptyList()),
        ),
    )

    private fun createStore(repo: NoteRepository = repository, scope: CoroutineScope) =
        NotesStore(ObserveNotesUseCase(repo), ObserveNoteTagsUseCase(repo)).apply { attach(scope) }

    @Test
    fun showsEverythingThenWaitsForTypingToStop() = runStoreTest {
        val store = createStore(scope = backgroundScope)
        assertEquals(listOf(1L, 2L, 3L), store.state.value.notes.map { it.id })
        assertEquals(listOf("food", "home"), store.state.value.tags)

        store.onIntent(NotesIntent.Search("soup"))
        advanceTimeBy(100)
        assertEquals(3, store.state.value.notes.size, "still typing")
        advanceTimeBy(100)
        assertEquals(listOf(1L), store.state.value.notes.map { it.id })
        assertEquals("soup", store.state.value.search)

        store.onIntent(NotesIntent.Search(""))
        assertEquals(3, store.state.value.notes.size, "clearing shows everything at once")
    }

    @Test
    fun aTagChipFiltersAndGoesAwayWithItsLastNote() = runStoreTest {
        val store = createStore(scope = backgroundScope)
        store.onIntent(NotesIntent.ChooseTag("home"))
        assertEquals(listOf(2L), store.state.value.notes.map { it.id })
        assertEquals("home", store.state.value.tag)

        repository.all.value = repository.all.value.filterNot { it.id == 2L }
        assertNull(store.state.value.tag)
        assertEquals(listOf(1L, 3L), store.state.value.notes.map { it.id })
    }

    @Test
    fun nothingSavedIsNotTheSameAsNothingFound() = runStoreTest {
        val empty = createStore(FilteringNotes(emptyList()), backgroundScope)
        assertTrue(empty.state.value.nothingSaved)

        val store = createStore(scope = backgroundScope)
        store.onIntent(NotesIntent.Search("zzz"))
        advanceTimeBy(200)
        assertEquals(emptyList(), store.state.value.notes)
        assertEquals(false, store.state.value.nothingSaved)
    }

    private class FilteringNotes(notes: List<Note>) : NoteRepository {
        val all = MutableStateFlow(notes)

        override fun observeNotes(search: String, tag: String?): Flow<List<Note>> = all.map { notes ->
            notes.filter { (search.isBlank() || it.title.contains(search, ignoreCase = true)) && (tag == null || tag in it.tags) }
        }
        override fun observeTags(): Flow<List<String>> = all.map { notes -> notes.flatMap { it.tags }.distinct().sorted() }
        override suspend fun note(id: Long): Note? = all.value.firstOrNull { it.id == id }
        override suspend fun noteWithUrl(url: String): Note? = null
        override suspend fun save(id: Long?, draft: NoteDraft): Long = 0
        override suspend fun setPinned(id: Long, pinned: Boolean) = Unit
        override suspend fun delete(id: Long) = Unit
    }

    private companion object {
        fun note(id: Long, title: String, tags: List<String>) =
            Note(id, NoteKind.Note, title, "", "", pinned = false, tags = tags, updatedAt = Instant.fromEpochMilliseconds(id))
    }
}
