package app.daylo.feature.assistant.data

import app.daylo.core.ai.AiConfig
import app.daylo.core.ai.AiError
import app.daylo.core.ai.AiResponse
import app.daylo.core.ai.AiResult
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.assistant.api.MedicineExtractResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.datetime.LocalTime

class GeminiMedicineExtractorTest {
    @Test
    fun extractsMedicineScheduleAndStrongAlertFlag() = runStoreTest {
        val extractor = GeminiMedicineExtractor(
            FakeAiConfigRepository(),
            RecordingAiClient(
                AiResult.Success(
                    AiResponse(
                        text = """{"name":"Augmentin","dose":"1 g tablet","times_24h":["21:00","09:00"],"duration_days":7,"strong_alert":true}""",
                        toolCalls = emptyList(),
                        rawModelSteps = emptyList(),
                    ),
                ),
            ),
        )
        val ok = assertIs<MedicineExtractResult.Success>(extractor.extract(byteArrayOf(7, 8), "en"))
        assertEquals("Augmentin", ok.data.name)
        assertEquals("1 g tablet", ok.data.dose)
        assertEquals(listOf(LocalTime(9, 0), LocalTime(21, 0)), ok.data.times)
        assertEquals(7, ok.data.durationDays)
        assertTrue(ok.data.strongAlert)
    }

    @Test
    fun mapsDisabledAndNetworkFailuresCleanly() = runStoreTest {
        val disabled = GeminiMedicineExtractor(
            FakeAiConfigRepository(AiConfig(enabled = false, hasApiKey = true)),
            RecordingAiClient(),
        )
        assertEquals(MedicineExtractResult.AiDisabled, disabled.extract(byteArrayOf(1), "ar"))

        val offline = GeminiMedicineExtractor(
            FakeAiConfigRepository(),
            RecordingAiClient(AiResult.Failure(AiError.Offline)),
        )
        assertEquals(MedicineExtractResult.Offline, offline.extract(byteArrayOf(1), "ar"))
    }
}
