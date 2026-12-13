package app.daylo.feature.assistant.data

import app.daylo.core.ai.AiConfig
import app.daylo.core.ai.AiContentPart
import app.daylo.core.ai.AiError
import app.daylo.core.ai.AiResponse
import app.daylo.core.ai.AiResult
import app.daylo.core.ai.AiStep
import app.daylo.core.common.Money
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.assistant.api.ReceiptScanCategory
import app.daylo.feature.assistant.api.ReceiptScanResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class GeminiReceiptScannerTest {
    @Test
    fun parsesReceiptClampsFutureDateAndMatchesKnownCategory() = runStoreTest {
        val config = FakeAiConfigRepository()
        val client = RecordingAiClient(
            AiResult.Success(
                AiResponse(
                    text = """{"amount_text":"245.50","date_iso":"2026-12-25","merchant":"Seoudi","note":"Groceries","category_id":2}""",
                    toolCalls = emptyList(),
                    rawModelSteps = emptyList(),
                ),
            ),
        )
        val scanner = GeminiReceiptScanner(config, client)
        val today = LocalDate(2026, 12, 10)
        val result = scanner.scan(
            jpegBytes = byteArrayOf(1, 2, 3),
            categories = listOf(ReceiptScanCategory(2L, "Food"), ReceiptScanCategory(3L, "Home")),
            today = today,
            languageTag = "en",
        )

        val ok = assertIs<ReceiptScanResult.Success>(result)
        assertEquals(Money(24_550), ok.data.amount)
        assertEquals(today, ok.data.date)
        assertEquals(2L, ok.data.suggestedCategoryId)
        assertEquals("Groceries", ok.data.note)
        val userStep = client.recorded.single().steps.single() as AiStep.UserInput
        assertTrue(userStep.parts.any { it is AiContentPart.JpegImage })
    }

    @Test
    fun shortCircuitsWhenDisabledOrMissingKeyAndMapsRateLimit() = runStoreTest {
        val disabled = GeminiReceiptScanner(
            FakeAiConfigRepository(AiConfig(enabled = false, hasApiKey = true)),
            RecordingAiClient(),
        )
        assertEquals(
            ReceiptScanResult.AiDisabled,
            disabled.scan(byteArrayOf(1), emptyList(), LocalDate(2026, 12, 10), "en"),
        )

        val missingKey = GeminiReceiptScanner(
            FakeAiConfigRepository(AiConfig(enabled = true, hasApiKey = false)),
            RecordingAiClient(),
        )
        assertEquals(
            ReceiptScanResult.MissingApiKey,
            missingKey.scan(byteArrayOf(1), emptyList(), LocalDate(2026, 12, 10), "en"),
        )

        val rateLimited = GeminiReceiptScanner(
            FakeAiConfigRepository(),
            RecordingAiClient(AiResult.Failure(AiError.RateLimited(42))),
        )
        assertEquals(
            ReceiptScanResult.RateLimited(42),
            rateLimited.scan(byteArrayOf(1), emptyList(), LocalDate(2026, 12, 10), "en"),
        )
    }
}
