package app.daylo.feature.savings.data.api

import app.daylo.feature.savings.api.SavingsAssistantApi
import app.daylo.feature.savings.api.SavingsGoalInfo
import app.daylo.feature.savings.domain.repository.SavingsRepository
import app.daylo.feature.savings.domain.rules.SavingsMath
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

class SavingsAssistantApiImpl(private val repository: SavingsRepository) : SavingsAssistantApi {
    override suspend fun listGoals(today: LocalDate): List<SavingsGoalInfo> =
        repository.observeGoals().first().map { goal ->
            SavingsGoalInfo(
                id = goal.id,
                name = goal.name,
                target = goal.target,
                saved = goal.saved,
                remaining = goal.remaining,
                percent = SavingsMath.percent(goal),
                deadline = goal.deadline,
                monthlyNeeded = SavingsMath.perMonth(goal, today),
            )
        }
}
