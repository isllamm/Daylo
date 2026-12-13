package app.daylo.feature.assistant.data

import app.daylo.core.ai.AiConfig
import app.daylo.core.ai.AiModel
import app.daylo.core.ai.AiResponse
import app.daylo.core.ai.AiResult
import app.daylo.core.ai.AiScope
import app.daylo.core.common.Money
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.domain.model.AssistantSendResult
import app.daylo.feature.assistant.domain.model.ProposedAction
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.bills.api.BillsAssistantApi
import app.daylo.feature.expenses.api.ExpenseCategoryInfo
import app.daylo.feature.expenses.api.ExpensesAssistantApi
import app.daylo.feature.medicine.api.ActiveMedicineInfo
import app.daylo.feature.medicine.api.MedicineAssistantApi
import app.daylo.feature.medicine.api.MedicineQuickDraft
import app.daylo.feature.medicine.api.PlannedDose
import app.daylo.feature.notes.api.NoteQuickDraft
import app.daylo.feature.notes.api.NoteSummaryItem
import app.daylo.feature.notes.api.NotesAssistantApi
import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.reading.api.ReadingAssistantApi
import app.daylo.feature.water.api.WaterDay
import app.daylo.feature.water.api.WaterToday
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class GeminiAssistantGatewayTest {
    private val clock = TestAppClock(LocalDateTime(2026, 12, 10, 9, 0))

    @Test
    fun parsesAndExecutesCreateMedicineWithDurationAndStrongAlert() = runStoreTest {
        val meds = FakeMedicineApi()
        val client = RecordingAiClient(
            AiResult.Success(
                AiResponse(
                    text = """
                        {
                          "reply":"Ready to add Augmentin.",
                          "action_type":"create_medicine",
                          "medical_notice":true,
                          "medicine_name":"Augmentin",
                          "medicine_dose":"1g",
                          "medicine_times":["09:00","21:00"],
                          "duration_days":7,
                          "strong_alert":true
                        }
                    """.trimIndent(),
                    toolCalls = emptyList(),
                    rawModelSteps = emptyList(),
                ),
            ),
        )
        val gateway = gateway(client = client, medicineApi = meds)
        val sent = gateway.sendMessage(AssistantContext.Medicine, emptyList(), "Add Augmentin", null, "en")
        val ok = assertIs<AssistantSendResult.Success>(sent)
        assertTrue(ok.reply.medicalNotice)
        val action = assertIs<ProposedAction.CreateMedicine>(ok.reply.action)
        assertTrue(action.strongAlert)
        assertTrue(gateway.executeAction(action))

        val created = meds.created.single()
        assertEquals("Augmentin", created.name)
        assertEquals(LocalDate(2026, 12, 16), created.endDate)
        assertTrue(created.strongAlert)
    }

    @Test
    fun hidesAndBlocksScopesDisabledInSettings() = runStoreTest {
        val expenses = FakeExpensesApi()
        val config = FakeAiConfigRepository(
            AiConfig(
                enabled = true,
                hasApiKey = true,
                keyHint = "AIza…1234",
                model = AiModel.Hydrogen,
                allowedScopes = AiScope.entries.toSet() - AiScope.Expenses,
            ),
        )
        val client = RecordingAiClient(
            AiResult.Success(
                AiResponse(
                    text = """{"reply":"Ok","action_type":"log_expense","medical_notice":false,"amount_text":"45","category_id":1,"expense_note":"Coffee"}""",
                    toolCalls = emptyList(),
                    rawModelSteps = emptyList(),
                ),
            ),
        )
        val gateway = gateway(config = config, client = client, expensesApi = expenses)
        val ok = assertIs<AssistantSendResult.Success>(
            gateway.sendMessage(AssistantContext.Today, emptyList(), "Coffee 45", null, "en"),
        )
        assertFalse(expenses.categoriesQueried, "disabled Expenses scope must not be read")
        assertNull(ok.reply.action, "action for disabled scope must be rejected")
    }

    @Test
    fun executesQuickNoteAndWaterThroughFeatureApis() = runStoreTest {
        val water = FakeWaterToday()
        val notes = FakeNotesApi()
        val gateway = gateway(waterToday = water, notesApi = notes)

        assertTrue(gateway.executeAction(ProposedAction.AddWater(250)))
        assertEquals(listOf(250), water.added)

        assertTrue(
            gateway.executeAction(
                ProposedAction.CreateNote(
                    isLink = true,
                    title = "Kotlin Docs",
                    body = "Reference",
                    url = "kotlinlang.org",
                    tags = listOf("kotlin", "kmp"),
                ),
            ),
        )
        assertEquals("kotlinlang.org", notes.created.single().url)
    }

    private fun gateway(
        config: FakeAiConfigRepository = FakeAiConfigRepository(),
        client: RecordingAiClient = RecordingAiClient(),
        medicineApi: FakeMedicineApi = FakeMedicineApi(),
        waterToday: FakeWaterToday = FakeWaterToday(),
        expensesApi: FakeExpensesApi = FakeExpensesApi(),
        billsApi: BillsAssistantApi = FakeBillsApi(),
        readingApi: ReadingAssistantApi = FakeReadingApi(),
        notesApi: FakeNotesApi = FakeNotesApi(),
    ) = GeminiAssistantGateway(
        configRepository = config,
        aiClient = client,
        medicineApi = medicineApi,
        waterToday = waterToday,
        expensesApi = expensesApi,
        billsApi = billsApi,
        readingApi = readingApi,
        notesApi = notesApi,
        clock = clock,
    )

    private class FakeMedicineApi : MedicineAssistantApi {
        val created = mutableListOf<MedicineQuickDraft>()
        override suspend fun listActive(): List<ActiveMedicineInfo> = emptyList()
        override suspend fun todayDoses(date: LocalDate): List<PlannedDose> = emptyList()
        override suspend fun createMedicine(draft: MedicineQuickDraft): Long {
            created += draft
            return 1L
        }
        override suspend fun markDose(medicineId: Long, date: LocalDate, time: LocalTime, taken: Boolean) = Unit
    }

    private class FakeWaterToday : WaterToday {
        val added = mutableListOf<Int>()
        override fun observeDay(date: LocalDate): Flow<WaterDay> = emptyFlow()
        override suspend fun add(amountMl: Int): Long {
            added += amountMl
            return 1L
        }
    }

    private class FakeExpensesApi : ExpensesAssistantApi {
        var categoriesQueried = false
        override suspend fun listCategories(): List<ExpenseCategoryInfo> {
            categoriesQueried = true
            return listOf(ExpenseCategoryInfo(1L, "food", "Food"))
        }
        override suspend fun recordExpense(amount: Money, categoryId: Long, note: String, date: LocalDate): Long = 1L
    }

    private class FakeBillsApi : BillsAssistantApi {
        override suspend fun listActiveBills(): List<BillDue> = emptyList()
        override suspend fun markPaid(billId: Long) = Unit
    }

    private class FakeReadingApi : ReadingAssistantApi {
        override suspend fun listReadingNow(): List<BookNow> = emptyList()
        override suspend fun addPages(bookId: Long, pages: Int): BookNow? = null
    }

    private class FakeNotesApi : NotesAssistantApi {
        val created = mutableListOf<NoteQuickDraft>()
        override suspend fun listTags(): List<String> = emptyList()
        override suspend fun search(query: String, tag: String?, limit: Int): List<NoteSummaryItem> = emptyList()
        override suspend fun createNote(draft: NoteQuickDraft): Long {
            created += draft
            return 1L
        }
    }
}
