package app.daylo.feature.assistant.data

import app.daylo.core.ai.AiClient
import app.daylo.core.ai.AiConfig
import app.daylo.core.ai.AiConfigRepository
import app.daylo.core.ai.AiContentPart
import app.daylo.core.ai.AiError
import app.daylo.core.ai.AiModel
import app.daylo.core.ai.AiRequest
import app.daylo.core.ai.AiResult
import app.daylo.core.ai.AiScope
import app.daylo.core.ai.AiStep
import app.daylo.core.ai.AiToolDeclaration
import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.bills.api.BillsAssistantApi
import app.daylo.feature.expenses.api.ExpenseCategoryInfo
import app.daylo.feature.expenses.api.ExpensesAssistantApi
import app.daylo.feature.medicine.api.ActiveMedicineInfo
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineAssistantApi
import app.daylo.feature.medicine.api.MedicineQuickDraft
import app.daylo.feature.medicine.api.PlannedDose
import app.daylo.feature.notes.api.NoteQuickDraft
import app.daylo.feature.notes.api.NotesAssistantApi
import app.daylo.feature.reading.api.BookNow
import app.daylo.feature.reading.api.ReadingAssistantApi
import app.daylo.feature.water.api.WaterToday
import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.domain.model.AssistantErrorKind
import app.daylo.feature.assistant.domain.model.AssistantMessage
import app.daylo.feature.assistant.domain.model.AssistantReply
import app.daylo.feature.assistant.domain.model.AssistantSendResult
import app.daylo.feature.assistant.domain.model.AssistantStatus
import app.daylo.feature.assistant.domain.model.ProposedAction
import app.daylo.feature.assistant.domain.repository.AssistantGateway
import app.daylo.feature.assistant.domain.rules.MoneyStringParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class GeminiAssistantGateway(
    private val configRepository: AiConfigRepository,
    private val aiClient: AiClient,
    private val medicineApi: MedicineAssistantApi,
    private val waterToday: WaterToday,
    private val expensesApi: ExpensesAssistantApi,
    private val billsApi: BillsAssistantApi,
    private val readingApi: ReadingAssistantApi,
    private val notesApi: NotesAssistantApi,
    private val toolExecutor: LocalToolExecutor,
    private val clock: AppClock,
) : AssistantGateway {

    override fun observeStatus(): Flow<AssistantStatus> =
        configRepository.config.map { cfg ->
            AssistantStatus(
                enabled = cfg.enabled,
                hasApiKey = cfg.hasApiKey,
                usingLiteModel = cfg.model == AiModel.Lite,
            )
        }

    override suspend fun switchToLiteModel() {
        configRepository.setModel(AiModel.Lite)
    }

    override suspend fun sendMessage(
        context: AssistantContext,
        history: List<AssistantMessage>,
        userText: String,
        imageJpeg: ByteArray?,
        languageTag: String,
    ): AssistantSendResult {
        val config = configRepository.config.first()
        if (!config.enabled) return AssistantSendResult.Failure(AssistantErrorKind.Disabled)
        if (!config.hasApiKey) return AssistantSendResult.Failure(AssistantErrorKind.MissingKey)

        val today = clock.today()
        val snapshot = loadSnapshot(config, today)
        val tools = toolExecutor.declarationsFor(config.allowedScopes)
        val systemInstruction = buildSystemInstruction(context, config, snapshot, tools, today, languageTag)
        var steps = buildSteps(history, userText, imageJpeg)
        var activeModel = config.model

        for (hop in 0 until MAX_TOOL_HOPS) {
            val request = AiRequest(
                model = activeModel,
                systemInstruction = systemInstruction,
                steps = steps,
                tools = tools,
                responseJsonSchema = assistantSchema,
                store = false,
            )
            when (val result = aiClient.generate(request)) {
                is AiResult.Failure -> return AssistantSendResult.Failure(
                    kind = result.error.toAssistantErrorKind(),
                    retryAfterSeconds = (result.error as? AiError.RateLimited)?.retryAfterSeconds,
                )
                is AiResult.Success -> {
                    val response = result.value
                    response.model?.let { activeModel = it }
                    if (response.toolCalls.isEmpty()) {
                        return buildSuccessReply(
                            rawText = response.text,
                            allowedScopes = config.allowedScopes,
                            snapshot = snapshot,
                            today = today,
                            hadImage = imageJpeg != null,
                        )
                    }
                    val toolResults = response.toolCalls.map { call ->
                        val output = toolExecutor.execute(call, config.allowedScopes, today)
                        AiStep.FunctionResult(callId = call.id, name = call.name, resultJson = output)
                    }
                    steps = steps + response.rawModelSteps.map { AiStep.RawModelStep(it) } + toolResults
                }
            }
        }

        val finalRequest = AiRequest(
            model = activeModel,
            systemInstruction = systemInstruction,
            steps = steps,
            tools = emptyList(),
            responseJsonSchema = assistantSchema,
            store = false,
        )
        return when (val result = aiClient.generate(finalRequest)) {
            is AiResult.Failure -> AssistantSendResult.Failure(
                kind = result.error.toAssistantErrorKind(),
                retryAfterSeconds = (result.error as? AiError.RateLimited)?.retryAfterSeconds,
            )
            is AiResult.Success -> buildSuccessReply(
                rawText = result.value.text,
                allowedScopes = config.allowedScopes,
                snapshot = snapshot,
                today = today,
                hadImage = imageJpeg != null,
            )
        }
    }

    private fun buildSuccessReply(
        rawText: String,
        allowedScopes: Set<AiScope>,
        snapshot: ContextSnapshot,
        today: LocalDate,
        hadImage: Boolean,
    ): AssistantSendResult.Success {
        val obj = parseJsonObject(rawText)
            ?: return AssistantSendResult.Success(AssistantReply(text = rawText.trim()))
        val replyText = obj.str("reply").trim().ifEmpty { rawText.trim() }
        val action = parseAction(
            obj = obj,
            allowedScopes = allowedScopes,
            snapshot = snapshot,
            today = today,
            hadImage = hadImage,
        )
        val isMedNotice = obj.boolOrNull("medical_notice") == true || action is ProposedAction.CreateMedicine
        return AssistantSendResult.Success(
            AssistantReply(
                text = replyText,
                action = action,
                medicalNotice = isMedNotice,
            ),
        )
    }

    override suspend fun executeAction(action: ProposedAction): Boolean = runCatching {
        when (action) {
            is ProposedAction.CreateMedicine -> {
                val today = clock.today()
                val endDate = action.durationDays?.takeIf { it > 0 }?.let { days ->
                    today.plus(DatePeriod(days = days - 1))
                }
                medicineApi.createMedicine(
                    MedicineQuickDraft(
                        name = action.name,
                        dose = action.dose,
                        times = action.times,
                        days = action.days,
                        perDose = action.perDose,
                        stock = action.stock,
                        refillAt = action.refillAt,
                        endDate = endDate,
                        strongAlert = action.strongAlert,
                    ),
                )
            }
            is ProposedAction.LogExpense -> {
                expensesApi.recordExpense(action.amount, action.categoryId, action.note, action.date)
            }
            is ProposedAction.MarkDose -> {
                medicineApi.markDose(action.medicineId, action.date, action.time, action.taken)
            }
            is ProposedAction.AddWater -> {
                waterToday.add(action.amountMl)
            }
            is ProposedAction.MarkBillPaid -> {
                billsApi.markPaid(action.billId)
            }
            is ProposedAction.AddReadingPages -> {
                readingApi.addPages(action.bookId, action.pages) ?: return false
            }
            is ProposedAction.CreateNote -> {
                notesApi.createNote(
                    NoteQuickDraft(
                        isLink = action.isLink,
                        title = action.title,
                        body = action.body,
                        url = action.url,
                        tags = action.tags,
                    ),
                )
            }
        }
        true
    }.getOrDefault(false)

    private suspend fun loadSnapshot(config: AiConfig, today: LocalDate): ContextSnapshot {
        val allowed = config.allowedScopes
        return ContextSnapshot(
            medicines = if (AiScope.Medicine in allowed) medicineApi.listActive() else emptyList(),
            todayDoses = if (AiScope.Medicine in allowed) medicineApi.todayDoses(today) else emptyList(),
            categories = if (AiScope.Expenses in allowed) expensesApi.listCategories() else emptyList(),
            activeBills = if (AiScope.Bills in allowed) billsApi.listActiveBills() else emptyList(),
            readingBooks = if (AiScope.Reading in allowed) readingApi.listReadingNow() else emptyList(),
            noteTags = if (AiScope.Notes in allowed) notesApi.listTags() else emptyList(),
        )
    }

    private fun buildSteps(
        history: List<AssistantMessage>,
        userText: String,
        imageJpeg: ByteArray?,
    ): List<AiStep> {
        val recent = history.takeLast(6).map { msg ->
            val roleText = if (msg.fromUser) "User: ${msg.text}" else "Assistant: ${msg.text}"
            AiStep.UserInput(listOf(AiContentPart.Text(roleText)))
        }
        val currentParts = buildList {
            if (imageJpeg != null) add(AiContentPart.JpegImage(imageJpeg))
            val promptText = userText.trim().ifEmpty { "Please inspect this image and help me log it in Daylo." }
            add(AiContentPart.Text(promptText))
        }
        return recent + AiStep.UserInput(currentParts)
    }

    private fun buildSystemInstruction(
        context: AssistantContext,
        config: AiConfig,
        snapshot: ContextSnapshot,
        tools: List<AiToolDeclaration>,
        today: LocalDate,
        languageTag: String,
    ): String = buildString {
        val lang = if (languageTag.lowercase().startsWith("ar")) "Arabic" else "English"
        appendLine("You are Daylo Assistant inside a personal daily-helper app (currency EGP, week starts Sunday).")
        appendLine("Today's date is $today (${today.dayOfWeek.name.lowercase()}). Active screen context: ${context.name}.")
        appendLine("Respond naturally in $lang (unless the user writes clearly in the other language). Be concise and practical.")
        appendLine("MEDICAL SAFETY: Never diagnose, prescribe, or recommend medical dosages. Help only with scheduling, reminders, and tracking what the user or label specifies.")
        appendLine("Output JSON matching the schema. Use action_type='none' for normal conversation or questions.")
        appendLine("Allowed data areas: ${config.allowedScopes.joinToString { it.name }}. Never propose an action for a disabled area.")
        if (tools.isNotEmpty()) {
            appendLine("When the user asks about their Daylo history, spending, medicine adherence, water, bills, savings, workouts, or notes, call the provided read-only tools before answering. Never invent numbers.")
        }
        if (snapshot.medicines.isNotEmpty() || snapshot.todayDoses.isNotEmpty()) {
            val meds = snapshot.medicines.joinToString("; ") { "${it.id}:${it.name}(${it.dose})" }
            val open = snapshot.todayDoses.filter { it.status == DoseStatus.Open }
                .joinToString("; ") { "medId=${it.medicineId}:${it.name}@${it.time}" }
            appendLine("Active medicines: [$meds]. Today open doses: [$open].")
        }
        if (snapshot.categories.isNotEmpty()) {
            appendLine("Expense categories: [${snapshot.categories.joinToString("; ") { "${it.id}:${it.name}" }}].")
        }
        if (snapshot.activeBills.isNotEmpty()) {
            appendLine("Active bills: [${snapshot.activeBills.joinToString("; ") { "${it.billId}:${it.name}(due ${it.dueDate})" }}].")
        }
        if (snapshot.readingBooks.isNotEmpty()) {
            appendLine("Currently reading: [${snapshot.readingBooks.joinToString("; ") { "${it.bookId}:${it.title}(p.${it.currentPage}/${it.totalPages ?: "?"})" }}].")
        }
        if (snapshot.noteTags.isNotEmpty()) {
            appendLine("Existing note tags: [${snapshot.noteTags.take(20).joinToString(", ")}].")
        }
    }

    private fun parseAction(
        obj: JsonObject,
        allowedScopes: Set<AiScope>,
        snapshot: ContextSnapshot,
        today: LocalDate,
        hadImage: Boolean,
    ): ProposedAction? {
        return when (obj.str("action_type").trim().lowercase()) {
            "create_medicine" -> {
                if (AiScope.Medicine !in allowedScopes) return null
                val name = obj.str("medicine_name").trim().takeIf { it.isNotEmpty() } ?: return null
                val times = obj.strArray("medicine_times")
                    .mapNotNull(::parseLocalTime24)
                    .distinct()
                    .sorted()
                    .ifEmpty { listOf(LocalTime(9, 0)) }
                ProposedAction.CreateMedicine(
                    name = name,
                    dose = obj.str("medicine_dose").trim(),
                    times = times,
                    days = parseDaysOfWeek(obj.strArray("medicine_days")),
                    durationDays = obj.intOrNull("duration_days")?.takeIf { it > 0 },
                    stock = obj.intOrNull("stock")?.takeIf { it >= 0 },
                    perDose = obj.intOrNull("per_dose")?.takeIf { it >= 1 } ?: 1,
                    refillAt = obj.intOrNull("refill_at")?.takeIf { it >= 0 } ?: 5,
                    strongAlert = obj.boolOrNull("strong_alert") ?: false,
                    fromPhoto = hadImage,
                )
            }
            "log_expense" -> {
                if (AiScope.Expenses !in allowedScopes) return null
                val money = MoneyStringParser.parseEgp(obj.str("amount_text")) ?: return null
                val requestedId = obj.longOrNull("category_id")
                val category = snapshot.categories.firstOrNull { it.id == requestedId }
                    ?: snapshot.categories.firstOrNull()
                    ?: return null
                val date = parseLocalDateIso(obj.str("date_iso"))?.let { minOf(it, today) } ?: today
                ProposedAction.LogExpense(
                    amount = money,
                    categoryId = category.id,
                    categoryName = category.name,
                    note = obj.str("expense_note").trim().take(80),
                    date = date,
                )
            }
            "mark_dose" -> {
                if (AiScope.Medicine !in allowedScopes) return null
                val requestedMedId = obj.longOrNull("dose_medicine_id")
                val openDoses = snapshot.todayDoses.filter { it.status == DoseStatus.Open }
                val targetDose = when {
                    requestedMedId != null -> openDoses.firstOrNull { it.medicineId == requestedMedId }
                        ?: snapshot.todayDoses.firstOrNull { it.medicineId == requestedMedId }
                    openDoses.size == 1 -> openDoses.single()
                    else -> null
                } ?: return null
                val time = parseLocalTime24(obj.str("dose_time"))
                    ?.takeIf { requested -> snapshot.todayDoses.any { it.medicineId == targetDose.medicineId && it.time == requested } }
                    ?: targetDose.time
                ProposedAction.MarkDose(
                    medicineId = targetDose.medicineId,
                    medicineName = targetDose.name,
                    date = today,
                    time = time,
                    taken = obj.boolOrNull("dose_taken") ?: true,
                )
            }
            "add_water" -> {
                if (AiScope.Water !in allowedScopes) return null
                val ml = obj.intOrNull("water_ml")?.takeIf { it in 1..5000 } ?: return null
                ProposedAction.AddWater(ml)
            }
            "mark_bill_paid" -> {
                if (AiScope.Bills !in allowedScopes) return null
                val requestedBillId = obj.longOrNull("bill_id")
                val bill = when {
                    requestedBillId != null -> snapshot.activeBills.firstOrNull { it.billId == requestedBillId }
                    snapshot.activeBills.size == 1 -> snapshot.activeBills.single()
                    else -> null
                } ?: return null
                ProposedAction.MarkBillPaid(
                    billId = bill.billId,
                    billName = bill.name,
                    amount = bill.amount,
                )
            }
            "add_reading_pages" -> {
                if (AiScope.Reading !in allowedScopes) return null
                val requestedBookId = obj.longOrNull("book_id")
                val book = when {
                    requestedBookId != null -> snapshot.readingBooks.firstOrNull { it.bookId == requestedBookId }
                    snapshot.readingBooks.size == 1 -> snapshot.readingBooks.single()
                    else -> null
                } ?: return null
                val pages = obj.intOrNull("pages")?.coerceIn(1, 500) ?: 10
                ProposedAction.AddReadingPages(
                    bookId = book.bookId,
                    bookTitle = book.title,
                    pages = pages,
                )
            }
            "create_note" -> {
                if (AiScope.Notes !in allowedScopes) return null
                val isLink = obj.boolOrNull("note_is_link") ?: false
                val title = obj.str("note_title").trim()
                val body = obj.str("note_body").trim()
                val url = obj.str("note_url").trim()
                if (title.isEmpty() && body.isEmpty() && url.isEmpty()) return null
                val tags = obj.strArray("note_tags").map { it.lowercase().take(24) }.distinct().take(8)
                ProposedAction.CreateNote(
                    isLink = isLink,
                    title = title,
                    body = body,
                    url = url,
                    tags = tags,
                )
            }
            else -> null
        }
    }

    private data class ContextSnapshot(
        val medicines: List<ActiveMedicineInfo>,
        val todayDoses: List<PlannedDose>,
        val categories: List<ExpenseCategoryInfo>,
        val activeBills: List<BillDue>,
        val readingBooks: List<BookNow>,
        val noteTags: List<String>,
    )

    private companion object {
        const val MAX_TOOL_HOPS = 4

        val assistantSchema = buildJsonObject {
            put("type", "object")
            put(
                "properties",
                buildJsonObject {
                    put("reply", jsonStringProp("Friendly reply to show the user in English or Arabic."))
                    put(
                        "action_type",
                        buildJsonObject {
                            put("type", "string")
                            put(
                                "enum",
                                buildJsonArray {
                                    add(JsonPrimitive("none"))
                                    add(JsonPrimitive("create_medicine"))
                                    add(JsonPrimitive("log_expense"))
                                    add(JsonPrimitive("mark_dose"))
                                    add(JsonPrimitive("add_water"))
                                    add(JsonPrimitive("mark_bill_paid"))
                                    add(JsonPrimitive("add_reading_pages"))
                                    add(JsonPrimitive("create_note"))
                                },
                            )
                            put("description", "Action card to propose for user confirmation, or 'none'.")
                        },
                    )
                    put("medical_notice", jsonBoolProp("True if medicine scheduling/image extraction disclaimer should be shown."))
                    put("medicine_name", jsonStringProp("Medicine name for create_medicine."))
                    put("medicine_dose", jsonStringProp("Dose label like '1 tablet' or '500 mg'."))
                    put("medicine_times", jsonStringArrayProp("24h HH:MM times for create_medicine."))
                    put("medicine_days", jsonStringArrayProp("Optional weekdays ['mon','tue',...] or empty for every day."))
                    put("duration_days", jsonIntOrNullProp("Course duration in days, or null."))
                    put("stock", jsonIntOrNullProp("Optional starting stock count, or null."))
                    put("per_dose", jsonIntOrNullProp("Units consumed per dose (default 1), or null."))
                    put("refill_at", jsonIntOrNullProp("Refill alert threshold, or null."))
                    put("strong_alert", jsonBoolProp("True if user asked for strong alert / alarm."))
                    put("amount_text", jsonStringProp("Expense amount in EGP digits (e.g. '145.50') for log_expense."))
                    put("category_id", jsonIntOrNullProp("Matching expense category id for log_expense."))
                    put("expense_note", jsonStringProp("Short note for log_expense."))
                    put("date_iso", jsonStringProp("Optional YYYY-MM-DD date for log_expense."))
                    put("dose_medicine_id", jsonIntOrNullProp("Medicine id for mark_dose."))
                    put("dose_time", jsonStringProp("24h HH:MM dose time for mark_dose."))
                    put("dose_taken", jsonBoolProp("True if taken, false if skipped."))
                    put("water_ml", jsonIntOrNullProp("Water amount in ml for add_water."))
                    put("bill_id", jsonIntOrNullProp("Bill id for mark_bill_paid."))
                    put("book_id", jsonIntOrNullProp("Book id for add_reading_pages."))
                    put("pages", jsonIntOrNullProp("Number of pages read for add_reading_pages."))
                    put("note_is_link", jsonBoolProp("True if create_note saves a URL link."))
                    put("note_title", jsonStringProp("Title for create_note."))
                    put("note_body", jsonStringProp("Body text for create_note."))
                    put("note_url", jsonStringProp("URL if note_is_link is true."))
                    put("note_tags", jsonStringArrayProp("Up to 8 lowercase tags for create_note."))
                },
            )
            put(
                "required",
                buildJsonArray {
                    add(JsonPrimitive("reply"))
                    add(JsonPrimitive("action_type"))
                    add(JsonPrimitive("medical_notice"))
                },
            )
        }
    }
}
