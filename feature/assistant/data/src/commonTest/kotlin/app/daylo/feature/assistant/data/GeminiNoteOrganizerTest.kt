package app.daylo.feature.assistant.data

import app.daylo.core.ai.AiConfig
import app.daylo.core.ai.AiError
import app.daylo.core.ai.AiResponse
import app.daylo.core.ai.AiResult
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.assistant.api.NoteOrganizeResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class GeminiNoteOrganizerTest {
    @Test
    fun normalizesSuggestedTagsTitleAndSummary() = runStoreTest {
        val organizer = GeminiNoteOrganizer(
            FakeAiConfigRepository(),
            RecordingAiClient(
                AiResult.Success(
                    AiResponse(
                        text = """
                            {
                              "suggested_title":"Brake Pad Maintenance",
                              "summary":"Schedule brake pad check and oil change before winter.",
                              "suggested_tags":["Car","Home","car","Auto Repair"]
                            }
                        """.trimIndent(),
                        toolCalls = emptyList(),
                        rawModelSteps = emptyList(),
                    ),
                ),
            ),
        )
        val ok = assertIs<NoteOrganizeResult.Success>(
            organizer.organize(
                isLink = false,
                title = "",
                body = "Change brake pads next month",
                url = "",
                existingTags = listOf("car", "home"),
                languageTag = "en",
            ),
        )
        assertEquals("Brake Pad Maintenance", ok.data.suggestedTitle)
        assertEquals("Schedule brake pad check and oil change before winter.", ok.data.summary)
        assertEquals(listOf("car", "home", "auto-repair"), ok.data.suggestedTags)
    }

    @Test
    fun mapsDisabledAndRateLimitedErrors() = runStoreTest {
        val disabled = GeminiNoteOrganizer(
            FakeAiConfigRepository(AiConfig(enabled = false, hasApiKey = true)),
            RecordingAiClient(),
        )
        assertEquals(
            NoteOrganizeResult.AiDisabled,
            disabled.organize(false, "", "body", "", emptyList(), "en"),
        )

        val limited = GeminiNoteOrganizer(
            FakeAiConfigRepository(),
            RecordingAiClient(AiResult.Failure(AiError.RateLimited(15))),
        )
        assertEquals(
            NoteOrganizeResult.RateLimited(15),
            limited.organize(false, "", "body", "", emptyList(), "en"),
        )
    }
}
