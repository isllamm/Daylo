package app.daylo.feature.assistant.data

import app.daylo.core.ai.AiScope
import app.daylo.core.ai.AiToolCall
import app.daylo.core.ai.AiToolDeclaration
import app.daylo.core.common.Money
import app.daylo.feature.bills.api.BillsAssistantApi
import app.daylo.feature.expenses.api.ExpensesAssistantApi
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineAssistantApi
import app.daylo.feature.notes.api.NotesAssistantApi
import app.daylo.feature.reading.api.ReadingAssistantApi
import app.daylo.feature.savings.api.SavingsAssistantApi
import app.daylo.feature.water.api.WaterAssistantApi
import app.daylo.feature.water.api.WaterToday
import app.daylo.feature.workout.api.WorkoutAssistantApi
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Executes local read-only Daylo queries requested by Gemini during an Interactions API turn,
 * enforcing per-area privacy toggles ([AiScope]) both when declaring tools and before execution.
 */
class LocalToolExecutor(
    private val medicineApi: MedicineAssistantApi,
    private val waterToday: WaterToday,
    private val waterApi: WaterAssistantApi,
    private val expensesToday: ExpensesToday,
    private val expensesApi: ExpensesAssistantApi,
    private val billsApi: BillsAssistantApi,
    private val readingApi: ReadingAssistantApi,
    private val notesApi: NotesAssistantApi,
    private val savingsApi: SavingsAssistantApi,
    private val workoutApi: WorkoutAssistantApi,
) {
    fun declarationsFor(allowedScopes: Set<AiScope>): List<AiToolDeclaration> = buildList {
        if (allowedScopes.any { it in OVERVIEW_SCOPES }) {
            add(
                AiToolDeclaration(
                    name = TOOL_TODAY_OVERVIEW,
                    description = "Get today's Daylo overview: due doses, water progress, current month spend, bills due soon, and reading progress.",
                    parameters = emptyObjectParams(),
                ),
            )
        }
        if (AiScope.Medicine in allowedScopes) {
            add(
                AiToolDeclaration(
                    name = TOOL_MEDICINE_ADHERENCE,
                    description = "Get medicine schedule adherence statistics (planned, taken, skipped, missed, percentage) for recent days.",
                    parameters = objectParams(
                        "days" to intParam("Lookback window in days (1 to 90, default 7)."),
                    ),
                ),
            )
        }
        if (AiScope.Expenses in allowedScopes) {
            add(
                AiToolDeclaration(
                    name = TOOL_SPENDING_SUMMARY,
                    description = "Get monthly spending total in EGP and breakdown by category.",
                    parameters = objectParams(
                        "year" to intParam("4-digit year, defaults to current year."),
                        "month" to intParam("Month number 1..12, defaults to current month."),
                    ),
                ),
            )
        }
        if (AiScope.Bills in allowedScopes) {
            add(
                AiToolDeclaration(
                    name = TOOL_UPCOMING_BILLS,
                    description = "Get active unpaid bills, due dates, overdue flags, and estimated monthly bills total.",
                    parameters = objectParams(
                        "days_ahead" to intParam("Horizon in days from today (default 14)."),
                    ),
                ),
            )
        }
        if (AiScope.Savings in allowedScopes) {
            add(
                AiToolDeclaration(
                    name = TOOL_SAVINGS_PROGRESS,
                    description = "Get all savings goals with target, saved, remaining, percent, deadlines, and needed monthly pace.",
                    parameters = emptyObjectParams(),
                ),
            )
        }
        if (AiScope.Notes in allowedScopes) {
            add(
                AiToolDeclaration(
                    name = TOOL_SEARCH_NOTES,
                    description = "Search the user's saved notes and links (supports Arabic and English FTS) or filter by tag.",
                    parameters = objectParams(
                        "query" to stringParam("Search words (empty string matches all notes)."),
                        "tag" to stringParam("Optional lowercase tag filter (empty string for any)."),
                    ),
                ),
            )
        }
        if (AiScope.Workout in allowedScopes) {
            add(
                AiToolDeclaration(
                    name = TOOL_WORKOUT_PROGRESS,
                    description = "Get recent workouts and exercise best sets/weights (in kg) and reps.",
                    parameters = objectParams(
                        "exercise" to stringParam("Optional exercise name filter (empty string for all)."),
                        "limit" to intParam("Max items to return (default 8)."),
                    ),
                ),
            )
        }
    }

    suspend fun execute(
        call: AiToolCall,
        allowedScopes: Set<AiScope>,
        today: LocalDate,
    ): String {
        val resultObj = when (call.name) {
            TOOL_TODAY_OVERVIEW -> {
                if (allowedScopes.none { it in OVERVIEW_SCOPES }) {
                    scopeDisabledError()
                } else {
                    todayOverview(allowedScopes, today)
                }
            }
            TOOL_MEDICINE_ADHERENCE -> {
                if (AiScope.Medicine !in allowedScopes) {
                    scopeDisabledError()
                } else {
                    medicineAdherence(call.arguments, today)
                }
            }
            TOOL_SPENDING_SUMMARY -> {
                if (AiScope.Expenses !in allowedScopes) {
                    scopeDisabledError()
                } else {
                    spendingSummary(call.arguments, today)
                }
            }
            TOOL_UPCOMING_BILLS -> {
                if (AiScope.Bills !in allowedScopes) {
                    scopeDisabledError()
                } else {
                    upcomingBills(call.arguments, today)
                }
            }
            TOOL_SAVINGS_PROGRESS -> {
                if (AiScope.Savings !in allowedScopes) {
                    scopeDisabledError()
                } else {
                    savingsProgress(today)
                }
            }
            TOOL_SEARCH_NOTES -> {
                if (AiScope.Notes !in allowedScopes) {
                    scopeDisabledError()
                } else {
                    searchNotes(call.arguments)
                }
            }
            TOOL_WORKOUT_PROGRESS -> {
                if (AiScope.Workout !in allowedScopes) {
                    scopeDisabledError()
                } else {
                    workoutProgress(call.arguments)
                }
            }
            else -> buildJsonObject { put("error", "unknown_tool") }
        }
        return resultObj.toString()
    }

    private suspend fun todayOverview(allowedScopes: Set<AiScope>, today: LocalDate): JsonObject {
        val water = if (AiScope.Water in allowedScopes) waterToday.observeDay(today).first() else null
        val monthSpend = if (AiScope.Expenses in allowedScopes) expensesToday.observeMonthTotal(today.yearMonth).first() else null
        val doses = if (AiScope.Medicine in allowedScopes) medicineApi.todayDoses(today) else emptyList()
        val bills = if (AiScope.Bills in allowedScopes) billsApi.listActiveBills() else emptyList()
        val books = if (AiScope.Reading in allowedScopes) readingApi.listReadingNow() else emptyList()
        val finishedThisYear = if (AiScope.Reading in allowedScopes) readingApi.finishedCountInYear(today.year) else null

        return buildJsonObject {
            put("today", today.toString())
            if (AiScope.Medicine in allowedScopes) {
                put(
                    "medicine",
                    buildJsonObject {
                        put("taken", doses.count { it.status == DoseStatus.Taken })
                        put("skipped", doses.count { it.status == DoseStatus.Skipped })
                        put("open", doses.count { it.status == DoseStatus.Open })
                        put(
                            "doses",
                            buildJsonArray {
                                doses.forEach { dose ->
                                    add(
                                        buildJsonObject {
                                            put("name", dose.name)
                                            put("dose", dose.dose)
                                            put("time", dose.time.toString())
                                            put("status", dose.status.name.lowercase())
                                        },
                                    )
                                }
                            },
                        )
                    },
                )
            }
            if (water != null) {
                val weekWater = waterApi.recentDays(7, today)
                val avgMl = if (weekWater.isEmpty()) 0 else weekWater.sumOf { it.totalMl } / weekWater.size
                put(
                    "water",
                    buildJsonObject {
                        put("today_ml", water.totalMl)
                        put("goal_ml", water.goalMl)
                        put("seven_day_avg_ml", avgMl)
                    },
                )
            }
            if (monthSpend != null) {
                put("month_spent", formatEgp(monthSpend))
            }
            if (AiScope.Bills in allowedScopes) {
                val horizon = today.plus(DatePeriod(days = 7))
                val soon = bills.filter { it.dueDate <= horizon }
                put(
                    "bills_due_within_7_days",
                    buildJsonArray {
                        soon.forEach { bill ->
                            add(
                                buildJsonObject {
                                    put("name", bill.name)
                                    put("egp", formatEgp(bill.amount))
                                    put("due_date", bill.dueDate.toString())
                                    put("overdue", bill.dueDate < today)
                                },
                            )
                        }
                    },
                )
            }
            if (AiScope.Reading in allowedScopes) {
                put(
                    "reading",
                    buildJsonObject {
                        put("finished_this_year", finishedThisYear ?: 0)
                        put(
                            "current_books",
                            buildJsonArray {
                                books.forEach { book ->
                                    add(
                                        buildJsonObject {
                                            put("title", book.title)
                                            put("current_page", book.currentPage)
                                            book.totalPages?.let { put("total_pages", it) }
                                        },
                                    )
                                }
                            },
                        )
                    },
                )
            }
        }
    }

    private suspend fun medicineAdherence(args: JsonObject, today: LocalDate): JsonObject {
        val days = (args.intOrNull("days") ?: 7).coerceIn(1, 90)
        val from = today.minus(DatePeriod(days = days - 1))
        val summary = medicineApi.adherenceSummary(from, today)
        val active = medicineApi.listActive()
        return buildJsonObject {
            put("from", summary.from.toString())
            put("to", summary.to.toString())
            put("planned", summary.totalPlanned)
            put("taken", summary.taken)
            put("skipped", summary.skipped)
            put("missed", summary.missed)
            put("adherence_percent", summary.adherencePercent)
            put(
                "active_medicines",
                buildJsonArray {
                    active.forEach { med ->
                        add(
                            buildJsonObject {
                                put("name", med.name)
                                put("dose", med.dose)
                                put("strong_alert", med.strongAlert)
                            },
                        )
                    }
                },
            )
        }
    }

    private suspend fun spendingSummary(args: JsonObject, today: LocalDate): JsonObject {
        val year = (args.intOrNull("year") ?: today.year).coerceIn(2000, 2100)
        val monthNum = (args.intOrNull("month") ?: today.month.ordinal + 1).coerceIn(1, 12)
        val target = YearMonth(year, Month.entries[monthNum - 1])
        val summary = expensesApi.monthSummary(target)
        return buildJsonObject {
            put("month", "${target.year}-${monthNum.toString().padStart(2, '0')}")
            put("spent_egp", formatEgp(summary.spentTotal))
            put("expense_count", summary.count)
            put(
                "by_category",
                buildJsonArray {
                    summary.byCategory.forEach { share ->
                        add(
                            buildJsonObject {
                                put("category", share.categoryName)
                                put("egp", formatEgp(share.spent))
                                put("percent", share.percent)
                            },
                        )
                    }
                },
            )
        }
    }

    private suspend fun upcomingBills(args: JsonObject, today: LocalDate): JsonObject {
        val daysAhead = (args.intOrNull("days_ahead") ?: 14).coerceIn(1, 90)
        val until = today.plus(DatePeriod(days = daysAhead))
        val active = billsApi.listActiveBills()
        val monthlyEstimate = billsApi.estimatedMonthlyTotal()
        return buildJsonObject {
            put("today", today.toString())
            put("monthly_estimate_egp", formatEgp(monthlyEstimate))
            put(
                "bills",
                buildJsonArray {
                    active.filter { it.dueDate <= until }.forEach { bill ->
                        add(
                            buildJsonObject {
                                put("name", bill.name)
                                put("egp", formatEgp(bill.amount))
                                put("due_date", bill.dueDate.toString())
                                put("overdue", bill.dueDate < today)
                            },
                        )
                    }
                },
            )
        }
    }

    private suspend fun savingsProgress(today: LocalDate): JsonObject {
        val goals = savingsApi.listGoals(today)
        return buildJsonObject {
            put(
                "goals",
                buildJsonArray {
                    goals.forEach { goal ->
                        add(
                            buildJsonObject {
                                put("name", goal.name)
                                put("saved_egp", formatEgp(goal.saved))
                                put("target_egp", formatEgp(goal.target))
                                put("remaining_egp", formatEgp(goal.remaining))
                                put("percent", goal.percent)
                                goal.deadline?.let { put("deadline", it.toString()) }
                                goal.monthlyNeeded?.let { put("monthly_needed_egp", formatEgp(it)) }
                            },
                        )
                    }
                },
            )
        }
    }

    private suspend fun searchNotes(args: JsonObject): JsonObject {
        val query = args.str("query").trim()
        val tag = args.str("tag").trim().takeIf { it.isNotEmpty() }
        val matches = notesApi.search(query = query, tag = tag, limit = 10)
        val tags = notesApi.listTags()
        return buildJsonObject {
            put("all_tags", buildJsonArray { tags.forEach { add(JsonPrimitive(it)) } })
            put(
                "matches",
                buildJsonArray {
                    matches.forEach { note ->
                        add(
                            buildJsonObject {
                                put("is_link", note.isLink)
                                put("title", note.title)
                                put("snippet", note.body.take(180))
                                if (note.url.isNotEmpty()) put("url", note.url)
                                put("tags", buildJsonArray { note.tags.forEach { add(JsonPrimitive(it)) } })
                            },
                        )
                    }
                },
            )
        }
    }

    private suspend fun workoutProgress(args: JsonObject): JsonObject {
        val exercise = args.str("exercise").trim().takeIf { it.isNotEmpty() }
        val limit = (args.intOrNull("limit") ?: 8).coerceIn(1, 15)
        val recent = workoutApi.recentWorkouts(limit = limit.coerceAtMost(10))
        val progress = workoutApi.exerciseProgress(query = exercise, limit = limit)
        return buildJsonObject {
            put(
                "recent_workouts",
                buildJsonArray {
                    recent.forEach { workout ->
                        add(
                            buildJsonObject {
                                put("date", workout.date.toString())
                                put("exercises", buildJsonArray { workout.exerciseNames.forEach { add(JsonPrimitive(it)) } })
                                put("sets", workout.setCount)
                            },
                        )
                    }
                },
            )
            put(
                "exercises",
                buildJsonArray {
                    progress.forEach { item ->
                        add(
                            buildJsonObject {
                                put("name", item.name)
                                put("kind", item.kind)
                                put("logged_sets_90d", item.loggedSets)
                                if (item.bestWeightGrams > 0) put("best_weight", formatKg(item.bestWeightGrams))
                                if (item.bestReps > 0) put("best_reps", item.bestReps)
                                if (item.bestSeconds > 0) put("best_seconds", item.bestSeconds)
                            },
                        )
                    }
                },
            )
        }
    }

    private fun scopeDisabledError(): JsonObject = buildJsonObject { put("error", "scope_disabled") }

    private fun emptyObjectParams(): JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {})
    }

    private fun objectParams(vararg props: Pair<String, JsonObject>): JsonObject = buildJsonObject {
        put("type", "object")
        put(
            "properties",
            buildJsonObject {
                props.forEach { (name, schema) -> put(name, schema) }
            },
        )
    }

    private fun intParam(description: String): JsonObject = buildJsonObject {
        put("type", "integer")
        put("description", description)
    }

    private fun stringParam(description: String): JsonObject = buildJsonObject {
        put("type", "string")
        put("description", description)
    }

    private fun formatEgp(money: Money): String {
        val sign = if (money.piasters < 0) "-" else ""
        val absPiasters = abs(money.piasters)
        val pounds = absPiasters / 100L
        val cents = absPiasters % 100L
        return if (cents == 0L) "$sign$pounds EGP" else "$sign$pounds.${cents.toString().padStart(2, '0')} EGP"
    }

    private fun formatKg(grams: Int): String {
        val whole = grams / 1000
        val frac = (grams % 1000) / 100
        return if (frac == 0) "$whole kg" else "$whole.$frac kg"
    }

    companion object {
        const val TOOL_TODAY_OVERVIEW = "get_today_overview"
        const val TOOL_MEDICINE_ADHERENCE = "get_medicine_adherence"
        const val TOOL_SPENDING_SUMMARY = "get_spending_summary"
        const val TOOL_UPCOMING_BILLS = "get_upcoming_bills"
        const val TOOL_SAVINGS_PROGRESS = "get_savings_progress"
        const val TOOL_SEARCH_NOTES = "search_notes"
        const val TOOL_WORKOUT_PROGRESS = "get_workout_progress"

        private val OVERVIEW_SCOPES = setOf(
            AiScope.Medicine,
            AiScope.Water,
            AiScope.Expenses,
            AiScope.Bills,
            AiScope.Reading,
        )
    }
}
