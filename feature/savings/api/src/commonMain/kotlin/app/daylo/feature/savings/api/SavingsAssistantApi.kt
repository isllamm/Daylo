package app.daylo.feature.savings.api

import app.daylo.core.common.Money
import kotlinx.datetime.LocalDate

data class SavingsGoalInfo(
    val id: Long,
    val name: String,
    val target: Money,
    val saved: Money,
    val remaining: Money,
    val percent: Int,
    val deadline: LocalDate?,
    val monthlyNeeded: Money?,
)

/** Savings capability exposed to the Assistant feature. */
interface SavingsAssistantApi {
    suspend fun listGoals(today: LocalDate): List<SavingsGoalInfo>
}
