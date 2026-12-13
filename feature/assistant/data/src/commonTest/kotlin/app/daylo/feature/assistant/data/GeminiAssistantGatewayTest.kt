package app.daylo.feature.assistant.data

import app.daylo.core.ai.AiConfig
import app.daylo.core.ai.AiModel
import app.daylo.core.ai.AiResponse
import app.daylo.core.ai.AiResult
import app.daylo.core.ai.AiScope
import app.daylo.core.ai.AiStep
import app.daylo.core.ai.AiToolCall
import app.daylo.core.common.Money
import app.daylo.core.testing.TestAppClock
import app.daylo.core.testing.runStoreTest
import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.domain.model.AssistantSendResult
import app.daylo.feature.assistant.domain.model.ProposedAction
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.bills.api.BillsAssistantApi
import app.daylo.feature.expenses.api.CategorySpendInfo
import app.daylo.feature.expenses.api.ExpenseCategoryInfo
import app.daylo.feature.expenses.api.ExpensesAssistantApi
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.expenses.api.MonthSpendSummary
import app.daylo.feature.medicine.api.ActiveMedicineInfo
import app.daylo.feature.medicine.api.MedicineAdherenceSummary
import app.daylo.feature.medicine.api.MedicineAssistantApi
import app.daylo.feature.medicine.api.MedicineQuickDraft
import app.daylo.feature.medicine.api.PlannedDose
import app.daylo.feature.notes.api.NoteQuickDraft
import app.daylo.feature.notes.api.NoteSummaryItem
import app.daylo.feature.notes.api.NotesAssistantApi
import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.reading.api.ReadingAssistantApi
import app.daylo.feature.savings.api.SavingsAssistantApi
import app.daylo.feature.savings.api.SavingsGoalInfo
import app.daylo.feature.water.api.WaterAssistantApi
import app.daylo.feature.water.api.WaterDay
import app.daylo.feature.water.api.WaterToday
import app.daylo.feature.workout.api.ExerciseProgressInfo
import app.daylo.feature.workout.api.WorkoutAssistantApi
import app.daylo.feature.workout.api.WorkoutHistoryInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.YearMonth
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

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
    fun hidesAndBlocksScopesDisabledInSettingsAndInTools() = runStoreTest {
        val expenses = FakeExpensesApi()
        val notes = FakeNotesApi()
        val config = FakeAiConfigRepository(
            AiConfig(
                enabled = true,
                hasApiKey = true,
                keyHint = "AIza…1234",
                model = AiModel.Hydrogen,
                allowedScopes = AiScope.entries.toSet() - AiScope.Expenses,
            ),
        )
        val client = RecordingAiClient().apply {
            queuedResults += AiResult.Success(
                AiResponse(
                    text = "",
                    toolCalls = listOf(AiToolCall("call-1", LocalToolExecutor.TOOL_SPENDING_SUMMARY, JsonObject(emptyMap()))),
                    rawModelSteps = listOf(buildJsonObject { put("type", "function_call"); put("id", "call-1") }),
                ),
            )
            queuedResults += AiResult.Success(
                AiResponse(
                    text = """{"reply":"Ok","action_type":"log_expense","medical_notice":false,"amount_text":"45","category_id":1,"expense_note":"Coffee"}""",
                    toolCalls = emptyList(),
                    rawModelSteps = emptyList(),
                ),
            )
        }
        val gateway = gateway(config = config, client = client, expensesApi = expenses, notesApi = notes)
        val ok = assertIs<AssistantSendResult.Success>(
            gateway.sendMessage(AssistantContext.Today, emptyList(), "How much did I spend and coffee 45", null, "en"),
        )
        assertFalse(expenses.categoriesQueried, "disabled Expenses scope must not be read")
        assertFalse(expenses.summaryQueried, "disabled Expenses summary must not be executed")
        assertFalse(client.recorded.first().tools.any { it.name == LocalToolExecutor.TOOL_SPENDING_SUMMARY })
        val fnResult = client.recorded[1].steps.filterIsInstance<AiStep.FunctionResult>().single()
        assertTrue("scope_disabled" in fnResult.resultJson)
        assertNull(ok.reply.action, "action for disabled scope must be rejected")
    }

    @Test
    fun runsMultiHopToolLoopReplayingRawStepsAndArabicNotesSearch() = runStoreTest {
        val notes = FakeNotesApi(
            matches = listOf(NoteSummaryItem(4L, isLink = false, title = "السيارة", body = "تغيير زيت الفرامل", url = "", tags = listOf("car"))),
        )
        val thoughtStep = buildJsonObject {
            put("type", "thought")
            put("signature", "sig_xyz")
        }
        val callStep = buildJsonObject {
            put("type", "function_call")
            put("id", "c-notes")
            put("name", LocalToolExecutor.TOOL_SEARCH_NOTES)
        }
        val client = RecordingAiClient().apply {
            queuedResults += AiResult.Success(
                AiResponse(
                    text = "",
                    toolCalls = listOf(
                        AiToolCall(
                            id = "c-notes",
                            name = LocalToolExecutor.TOOL_SEARCH_NOTES,
                            arguments = buildJsonObject {
                                put("query", JsonPrimitive("الفرامل"))
                                put("tag", JsonPrimitive(""))
                            },
                        ),
                    ),
                    rawModelSteps = listOf(thoughtStep, callStep),
                ),
            )
            queuedResults += AiResult.Success(
                AiResponse(
                    text = """{"reply":"وجدت ملاحظة عن تغيير زيت الفرامل.","action_type":"none","medical_notice":false}""",
                    toolCalls = emptyList(),
                    rawModelSteps = emptyList(),
                ),
            )
        }

        val gateway = gateway(client = client, notesApi = notes)
        val ok = assertIs<AssistantSendResult.Success>(
            gateway.sendMessage(AssistantContext.Notes, emptyList(), "فين ملاحظة الفرامل؟", null, "ar"),
        )
        assertEquals("وجدت ملاحظة عن تغيير زيت الفرامل.", ok.reply.text)
        assertEquals(listOf("الفرامل"), notes.queries)
        assertEquals(2, client.recorded.size)
        val replayed = client.recorded[1].steps
        assertTrue(replayed.any { it is AiStep.RawModelStep && it.json == thoughtStep })
        val fnResult = replayed.filterIsInstance<AiStep.FunctionResult>().single()
        assertTrue("تغيير زيت الفرامل" in fnResult.resultJson)
    }

    @Test
    fun stopsAfterFourToolHopsWithToollessFinalSynthesis() = runStoreTest {
        val call = AiToolCall("c-loop", LocalToolExecutor.TOOL_SAVINGS_PROGRESS, JsonObject(emptyMap()))
        val toolResp = AiResult.Success(
            AiResponse(
                text = "",
                toolCalls = listOf(call),
                rawModelSteps = listOf(buildJsonObject { put("type", "function_call"); put("id", "c-loop") }),
            ),
        )
        val client = RecordingAiClient().apply {
            repeat(4) { queuedResults += toolResp }
            queuedResults += AiResult.Success(
                AiResponse(
                    text = """{"reply":"Emergency Fund is at 50%.","action_type":"none","medical_notice":false}""",
                    toolCalls = emptyList(),
                    rawModelSteps = emptyList(),
                ),
            )
        }
        val gateway = gateway(client = client)
        val ok = assertIs<AssistantSendResult.Success>(
            gateway.sendMessage(AssistantContext.Savings, emptyList(), "Savings status?", null, "en"),
        )
        assertEquals("Emergency Fund is at 50%.", ok.reply.text)
        assertEquals(5, client.recorded.size)
        assertTrue(client.recorded.last().tools.isEmpty(), "final synthesis after 4 hops must pass no tools")
    }

    @Test
    fun sticksToFallbackLiteModelForSubsequentToolHops() = runStoreTest {
        val config = FakeAiConfigRepository(
            AiConfig(enabled = true, hasApiKey = true, keyHint = "AIza…1234", model = AiModel.Hydrogen),
        )
        val client = RecordingAiClient().apply {
            queuedResults += AiResult.Success(
                AiResponse(
                    text = "",
                    toolCalls = listOf(AiToolCall("c-1", LocalToolExecutor.TOOL_SAVINGS_PROGRESS, JsonObject(emptyMap()))),
                    rawModelSteps = listOf(buildJsonObject { put("type", "thought"); put("signature", "lite_sig") }),
                    model = AiModel.Lite,
                ),
            )
            queuedResults += AiResult.Success(
                AiResponse(
                    text = """{"reply":"Done.","action_type":"none","medical_notice":false}""",
                    toolCalls = emptyList(),
                    rawModelSteps = emptyList(),
                    model = AiModel.Lite,
                ),
            )
        }
        val gateway = gateway(config = config, client = client)
        val ok = assertIs<AssistantSendResult.Success>(
            gateway.sendMessage(AssistantContext.Savings, emptyList(), "Savings status?", null, "en"),
        )
        assertEquals("Done.", ok.reply.text)
        assertEquals(2, client.recorded.size)
        assertEquals(AiModel.Hydrogen, client.recorded[0].model)
        assertEquals(AiModel.Lite, client.recorded[1].model)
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
        waterApi: WaterAssistantApi = FakeWaterApi(),
        expensesToday: ExpensesToday = FakeExpensesToday(),
        expensesApi: FakeExpensesApi = FakeExpensesApi(),
        billsApi: BillsAssistantApi = FakeBillsApi(),
        readingApi: ReadingAssistantApi = FakeReadingApi(),
        notesApi: FakeNotesApi = FakeNotesApi(),
        savingsApi: SavingsAssistantApi = FakeSavingsApi(),
        workoutApi: WorkoutAssistantApi = FakeWorkoutApi(),
    ): GeminiAssistantGateway {
        val executor = LocalToolExecutor(
            medicineApi = medicineApi,
            waterToday = waterToday,
            waterApi = waterApi,
            expensesToday = expensesToday,
            expensesApi = expensesApi,
            billsApi = billsApi,
            readingApi = readingApi,
            notesApi = notesApi,
            savingsApi = savingsApi,
            workoutApi = workoutApi,
        )
        return GeminiAssistantGateway(
            configRepository = config,
            aiClient = client,
            medicineApi = medicineApi,
            waterToday = waterToday,
            expensesApi = expensesApi,
            billsApi = billsApi,
            readingApi = readingApi,
            notesApi = notesApi,
            toolExecutor = executor,
            clock = clock,
        )
    }

    private class FakeMedicineApi : MedicineAssistantApi {
        val created = mutableListOf<MedicineQuickDraft>()
        override suspend fun listActive(): List<ActiveMedicineInfo> = emptyList()
        override suspend fun todayDoses(date: LocalDate): List<PlannedDose> = emptyList()
        override suspend fun adherenceSummary(from: LocalDate, to: LocalDate): MedicineAdherenceSummary =
            MedicineAdherenceSummary(from, to, 10, 9, 1, 0, 90)
        override suspend fun createMedicine(draft: MedicineQuickDraft): Long {
            created += draft
            return 1L
        }
        override suspend fun markDose(medicineId: Long, date: LocalDate, time: LocalTime, taken: Boolean) = Unit
    }

    private class FakeWaterToday : WaterToday {
        val added = mutableListOf<Int>()
        override fun observeDay(date: LocalDate): Flow<WaterDay> = MutableStateFlow(WaterDay(date, 1000, 2500))
        override suspend fun add(amountMl: Int): Long {
            added += amountMl
            return 1L
        }
    }

    private class FakeWaterApi : WaterAssistantApi {
        override suspend fun recentDays(days: Int, today: LocalDate): List<WaterDay> =
            listOf(WaterDay(today, 1000, 2500))
    }

    private class FakeExpensesToday : ExpensesToday {
        override fun observeMonthTotal(month: YearMonth): Flow<Money> = MutableStateFlow(Money.pounds(500))
    }

    private class FakeExpensesApi : ExpensesAssistantApi {
        var categoriesQueried = false
        var summaryQueried = false
        override suspend fun listCategories(): List<ExpenseCategoryInfo> {
            categoriesQueried = true
            return listOf(ExpenseCategoryInfo(1L, "food", "Food"))
        }
        override suspend fun monthSummary(month: YearMonth): MonthSpendSummary {
            summaryQueried = true
            return MonthSpendSummary(
                month = month,
                spentTotal = Money.pounds(500),
                byCategory = listOf(CategorySpendInfo("Food", Money.pounds(500), 100)),
                count = 2,
            )
        }
        override suspend fun recordExpense(amount: Money, categoryId: Long, note: String, date: LocalDate): Long = 1L
    }

    private class FakeBillsApi : BillsAssistantApi {
        override suspend fun listActiveBills(): List<BillDue> = emptyList()
        override suspend fun estimatedMonthlyTotal(): Money = Money.Zero
        override suspend fun markPaid(billId: Long) = Unit
    }

    private class FakeReadingApi : ReadingAssistantApi {
        override suspend fun listReadingNow(): List<BookNow> = emptyList()
        override suspend fun finishedCountInYear(year: Int): Int = 3
        override suspend fun addPages(bookId: Long, pages: Int): BookNow? = null
    }

    private class FakeNotesApi(
        private val matches: List<NoteSummaryItem> = emptyList(),
    ) : NotesAssistantApi {
        val created = mutableListOf<NoteQuickDraft>()
        val queries = mutableListOf<String>()
        override suspend fun listTags(): List<String> = emptyList()
        override suspend fun search(query: String, tag: String?, limit: Int): List<NoteSummaryItem> {
            queries += query
            return matches
        }
        override suspend fun createNote(draft: NoteQuickDraft): Long {
            created += draft
            return 1L
        }
    }

    private class FakeSavingsApi : SavingsAssistantApi {
        override suspend fun listGoals(today: LocalDate): List<SavingsGoalInfo> = listOf(
            SavingsGoalInfo(
                id = 1L,
                name = "Emergency Fund",
                target = Money.pounds(10_000),
                saved = Money.pounds(5_000),
                remaining = Money.pounds(5_000),
                percent = 50,
                deadline = null,
                monthlyNeeded = null,
            ),
        )
    }

    private class FakeWorkoutApi : WorkoutAssistantApi {
        override suspend fun recentWorkouts(limit: Int): List<WorkoutHistoryInfo> = emptyList()
        override suspend fun exerciseProgress(query: String?, limit: Int): List<ExerciseProgressInfo> = emptyList()
    }
}
