package app.daylo.feature.savings.domain.model

import app.daylo.core.common.Money
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

data class SavingsGoal(
    val id: Long,
    val name: String,
    val target: Money,
    val deadline: LocalDate?,
    val saved: Money,
) {
    val progress: Float get() = if (target.piasters <= 0) 0f else (saved.piasters.toFloat() / target.piasters).coerceIn(0f, 1f)
    val remaining: Money get() = Money((target.piasters - saved.piasters).coerceAtLeast(0))
    val reached: Boolean get() = target.piasters > 0 && saved >= target
}

/** Money put in (positive [amount]) or taken out (negative). */
data class SavingsEntry(val id: Long, val goalId: Long, val amount: Money, val at: Instant, val note: String)

data class GoalDraft(val name: String, val target: Money?, val deadline: LocalDate?)

enum class GoalError { NameMissing, TargetMissing }

enum class MoveError { AmountMissing, NotEnoughSaved }
