package app.daylo.feature.assistant.domain.model

import app.daylo.core.common.Money
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Identifies which tab/screen opened the assistant so starters and context match. */
enum class AssistantContext {
    Today,
    Medicine,
    Water,
    Workout,
    Expenses,
    Bills,
    Savings,
    Reading,
    Notes,
}

/** Typed action card that the user must explicitly confirm before Daylo writes any data. */
sealed interface ProposedAction {
    data class CreateMedicine(
        val name: String,
        val dose: String,
        val times: List<LocalTime>,
        val days: Set<DayOfWeek>,
        val durationDays: Int?,
        val stock: Int?,
        val perDose: Int,
        val refillAt: Int,
        val strongAlert: Boolean,
        val fromPhoto: Boolean = false,
    ) : ProposedAction

    data class LogExpense(
        val amount: Money,
        val categoryId: Long,
        val categoryName: String,
        val note: String,
        val date: LocalDate,
    ) : ProposedAction

    data class MarkDose(
        val medicineId: Long,
        val medicineName: String,
        val date: LocalDate,
        val time: LocalTime,
        val taken: Boolean,
    ) : ProposedAction

    data class AddWater(
        val amountMl: Int,
    ) : ProposedAction

    data class MarkBillPaid(
        val billId: Long,
        val billName: String,
        val amount: Money,
    ) : ProposedAction

    data class AddReadingPages(
        val bookId: Long,
        val bookTitle: String,
        val pages: Int,
    ) : ProposedAction

    data class CreateNote(
        val isLink: Boolean,
        val title: String,
        val body: String,
        val url: String,
        val tags: List<String>,
    ) : ProposedAction
}

enum class ActionStatus { Pending, Confirmed, Cancelled, Failed }

data class AssistantMessage(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    val hasImage: Boolean = false,
    val action: ProposedAction? = null,
    val actionStatus: ActionStatus = ActionStatus.Pending,
    val isMedicalNotice: Boolean = false,
)

enum class AssistantErrorKind {
    Disabled,
    MissingKey,
    InvalidKey,
    RateLimited,
    Offline,
    Timeout,
    Safety,
    Failed,
}

data class AssistantReply(
    val text: String,
    val action: ProposedAction? = null,
    val medicalNotice: Boolean = false,
)

sealed interface AssistantSendResult {
    data class Success(val reply: AssistantReply) : AssistantSendResult
    data class Failure(
        val kind: AssistantErrorKind,
        val retryAfterSeconds: Int? = null,
    ) : AssistantSendResult
}

data class AssistantStatus(
    val enabled: Boolean = false,
    val hasApiKey: Boolean = false,
    val usingLiteModel: Boolean = false,
)
