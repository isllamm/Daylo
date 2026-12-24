package app.daylo.feature.rituals.domain.rules

import app.daylo.core.common.Money
import app.daylo.feature.rituals.domain.model.CaptureDraft
import kotlin.test.Test
import kotlin.test.assertEquals

class QuickCaptureParserTest {
    @Test
    fun parsesMultipleEnglishExpenses() {
        val drafts = QuickCaptureParser.parse("200 fuel, 85 coffee, pay internet 420")
        assertEquals(
            listOf(
                CaptureDraft.Expense(Money(20_000), "fuel"),
                CaptureDraft.Expense(Money(8_500), "coffee"),
                CaptureDraft.Expense(Money(42_000), "internet"),
            ),
            drafts,
        )
    }

    @Test
    fun parsesArabicDigitsAndWater() {
        val drafts = QuickCaptureParser.parse("٢٥٠ مل مية، ١٥٠ بنزين")
        assertEquals(
            listOf(
                CaptureDraft.Water(250),
                CaptureDraft.Expense(Money(15_000), "بنزين"),
            ),
            drafts,
        )
    }

    @Test
    fun parsesTaskWithPrayerAnchorAndNote() {
        val drafts = QuickCaptureParser.parse("call doctor after asr, note: bring lab report")
        assertEquals(
            listOf(
                CaptureDraft.Task("call doctor after asr", anchorPrayer = "Asr"),
                CaptureDraft.Note("bring lab report"),
            ),
            drafts,
        )
    }

    @Test
    fun keepsQuantityTasksAsTasks() {
        val drafts = QuickCaptureParser.parse("read 20 pages")
        assertEquals(listOf(CaptureDraft.Task("read 20 pages", anchorPrayer = null)), drafts)
    }
}
