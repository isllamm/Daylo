package app.daylo.feature.rituals.domain.model

import app.daylo.core.common.Money
import kotlinx.datetime.LocalDate

data class DailyTask(
    val id: Long,
    val title: String,
    val date: LocalDate,
    val anchorPrayer: String? = null,
    val done: Boolean = false,
    val position: Int = 0,
)

data class Habit(
    val id: Long,
    val name: String,
    val weeklyTarget: Int,
    val colorArgb: Long,
    val active: Boolean = true,
)

data class HabitProgress(
    val habit: Habit,
    val doneDates: Set<LocalDate>,
    val weekDays: List<LocalDate>,
    val doneThisWeek: Int,
    val doneToday: Boolean,
) {
    val targetMet: Boolean get() = doneThisWeek >= habit.weeklyTarget
}

data class FocusSession(
    val id: Long,
    val label: String,
    val durationMinutes: Int,
    val date: LocalDate,
)

/** A typed action proposed by the offline bilingual quick-capture parser. */
sealed interface CaptureDraft {
    data class Expense(val amount: Money, val note: String) : CaptureDraft
    data class Water(val amountMl: Int) : CaptureDraft
    data class Task(val title: String, val anchorPrayer: String? = null) : CaptureDraft
    data class Note(val text: String) : CaptureDraft
}
