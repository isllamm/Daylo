package app.daylo.feature.notes.presentation

import app.cash.turbine.test
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.assistant.api.NoteOrganizeData
import app.daylo.feature.assistant.api.NoteOrganizeResult
import app.daylo.feature.assistant.api.NoteOrganizer
import app.daylo.feature.notes.domain.model.Note
import app.daylo.feature.notes.domain.model.NoteDraft
import app.daylo.feature.notes.domain.repository.NoteRepository
import app.daylo.feature.notes.domain.usecase.DeleteNoteUseCase
import app.daylo.feature.notes.domain.usecase.GetNoteUseCase
import app.daylo.feature.notes.domain.usecase.ObserveNoteOrganizeReadyUseCase
import app.daylo.feature.notes.domain.usecase.ObserveNoteTagsUseCase
import app.daylo.feature.notes.domain.usecase.OrganizeNoteUseCase
import app.daylo.feature.notes.domain.usecase.SaveNoteUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class NoteEditStoreTest {
    private val repository = MemoryNoteRepository()
    private val organizer = FakeOrganizer()

    private fun createStore(scope: CoroutineScope, noteId: Long? = null, startAsLink: Boolean = false) = NoteEditStore(
        noteId = noteId,
        startAsLink = startAsLink,
        getNote = GetNoteUseCase(repository),
        saveNote = SaveNoteUseCase(repository),
        deleteNote = DeleteNoteUseCase(repository),
        observeTags = ObserveNoteTagsUseCase(repository),
        observeOrganizeReady = ObserveNoteOrganizeReadyUseCase(organizer),
        organizeNote = OrganizeNoteUseCase(organizer),
    ).apply { attach(scope) }

    @Test
    fun organizingFillsBlankTitleMergesTagsAndShowsSummary() = runStoreTest {
        organizer.ready.value = true
        organizer.nextResult = NoteOrganizeResult.Success(
            NoteOrganizeData(
                suggestedTitle = "Car Service Checklist",
                summary = "Replace front brake pads and engine oil this weekend.",
                suggestedTags = listOf("car", "home", "t1", "t2", "t3", "t4", "t5", "t6", "t7"),
            ),
        )
        val store = createStore(backgroundScope)
        assertTrue(store.state.value.aiReady)
        store.onIntent(NoteEditIntent.Body("Check brake pads and oil change"))
        store.onIntent(NoteEditIntent.TagsText("urgent"))

        store.effects.test {
            store.onIntent(NoteEditIntent.OrganizeWithAi("en"))
            assertEquals(NoteEditEffect.Organized, awaitItem())
        }
        assertEquals("Car Service Checklist", store.state.value.title)
        assertEquals("Replace front brake pads and engine oil this weekend.", store.state.value.aiSummary)
        assertEquals("urgent, car, home, t1, t2, t3, t4, t5", store.state.value.tagsText)

        store.onIntent(NoteEditIntent.DismissSummary)
        assertNull(store.state.value.aiSummary)
    }

    @Test
    fun organizingPreservesExistingTitleAndMapsRateLimitAndOffline() = runStoreTest {
        organizer.ready.value = true
        organizer.nextResult = NoteOrganizeResult.Success(
            NoteOrganizeData("Ignored Title", "Summary.", listOf("kmp")),
        )
        val store = createStore(backgroundScope)
        store.onIntent(NoteEditIntent.Title("My Own Title"))
        store.onIntent(NoteEditIntent.Body("Kotlin notes"))
        store.effects.test {
            store.onIntent(NoteEditIntent.OrganizeWithAi("en"))
            assertEquals(NoteEditEffect.Organized, awaitItem())
            assertEquals("My Own Title", store.state.value.title)

            organizer.nextResult = NoteOrganizeResult.RateLimited(12)
            store.onIntent(NoteEditIntent.OrganizeWithAi("en"))
            assertEquals(NoteEditEffect.OrganizeRateLimited, awaitItem())

            organizer.nextResult = NoteOrganizeResult.Offline
            store.onIntent(NoteEditIntent.OrganizeWithAi("en"))
            assertEquals(NoteEditEffect.OrganizeOffline, awaitItem())
        }
    }

    private class FakeOrganizer : NoteOrganizer {
        val ready = MutableStateFlow(false)
        var nextResult: NoteOrganizeResult = NoteOrganizeResult.Failed

        override fun observeReady(): Flow<Boolean> = ready

        override suspend fun organize(
            isLink: Boolean,
            title: String,
            body: String,
            url: String,
            existingTags: List<String>,
            languageTag: String,
        ): NoteOrganizeResult = nextResult
    }

    private class MemoryNoteRepository : NoteRepository {
        override fun observeNotes(search: String, tag: String?): Flow<List<Note>> = MutableStateFlow(emptyList())
        override fun observeTags(): Flow<List<String>> = MutableStateFlow(listOf("car", "home"))
        override suspend fun note(id: Long): Note? = null
        override suspend fun noteWithUrl(url: String): Note? = null
        override suspend fun save(id: Long?, draft: NoteDraft): Long = 1L
        override suspend fun setPinned(id: Long, pinned: Boolean) = Unit
        override suspend fun delete(id: Long) = Unit
    }
}
