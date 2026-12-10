package app.daylo.feature.notes

import app.daylo.core.testing.runViewModelTest
import app.daylo.feature.notes.domain.Note
import app.daylo.feature.notes.domain.NoteDraft
import app.daylo.feature.notes.domain.NoteKind
import app.daylo.feature.notes.domain.NoteRepository
import app.daylo.feature.notes.presentation.NotesIntent
import app.daylo.feature.notes.presentation.NotesViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.advanceTimeBy
import kotlin.time.Instant

class NotesViewModelTest {
    private val repository = FilteringNotes(
        listOf(
            note(1, "Lentil soup", listOf("food")),
            note(2, "Car service", listOf("home")),
            note(3, "Navigation 3", emptyList()),
        ),
    )

    @Test
    fun showsEverythingThenWaitsForTypingToStop() = runViewModelTest {
        val viewModel = NotesViewModel(repository)
        assertEquals(listOf(1L, 2L, 3L), viewModel.state.value.notes.map { it.id })
        assertEquals(listOf("food", "home"), viewModel.state.value.tags)

        viewModel.onIntent(NotesIntent.Search("soup"))
        advanceTimeBy(100)
        assertEquals(3, viewModel.state.value.notes.size, "still typing")
        advanceTimeBy(100)
        assertEquals(listOf(1L), viewModel.state.value.notes.map { it.id })
        assertEquals("soup", viewModel.state.value.search)

        viewModel.onIntent(NotesIntent.Search(""))
        assertEquals(3, viewModel.state.value.notes.size, "clearing shows everything at once")
    }

    @Test
    fun aTagChipFiltersAndGoesAwayWithItsLastNote() = runViewModelTest {
        val viewModel = NotesViewModel(repository)
        viewModel.onIntent(NotesIntent.ChooseTag("home"))
        assertEquals(listOf(2L), viewModel.state.value.notes.map { it.id })
        assertEquals("home", viewModel.state.value.tag)

        repository.all.value = repository.all.value.filterNot { it.id == 2L }
        assertNull(viewModel.state.value.tag)
        assertEquals(listOf(1L, 3L), viewModel.state.value.notes.map { it.id })
    }

    @Test
    fun nothingSavedIsNotTheSameAsNothingFound() = runViewModelTest {
        val empty = NotesViewModel(FilteringNotes(emptyList()))
        assertTrue(empty.state.value.nothingSaved)

        val viewModel = NotesViewModel(repository)
        viewModel.onIntent(NotesIntent.Search("zzz"))
        advanceTimeBy(200)
        assertEquals(emptyList(), viewModel.state.value.notes)
        assertEquals(false, viewModel.state.value.nothingSaved)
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
