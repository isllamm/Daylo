package app.daylo.feature.savings.data

import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.database.savings.SavingsDao
import app.daylo.core.database.savings.SavingsEntryEntity
import app.daylo.core.database.savings.SavingsGoalEntity
import app.daylo.feature.savings.domain.SavingsEntry
import app.daylo.feature.savings.domain.SavingsGoal
import app.daylo.feature.savings.domain.SavingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class RoomSavingsRepository(
    private val dao: SavingsDao,
    private val clock: AppClock,
) : SavingsRepository {
    override fun observeGoals(): Flow<List<SavingsGoal>> =
        combine(dao.observeGoals(), dao.observeTotals()) { goals, totals ->
            val byGoal = totals.associate { it.goalId to it.total }
            goals.map { it.toGoal(byGoal[it.id] ?: 0) }
        }

    override fun observeGoal(id: Long): Flow<SavingsGoal?> = observeGoals().map { goals -> goals.firstOrNull { it.id == id } }

    override fun observeEntries(goalId: Long): Flow<List<SavingsEntry>> =
        dao.observeEntries(goalId).map { rows ->
            rows.map { SavingsEntry(it.id, it.goalId, Money(it.amountPiasters), Instant.fromEpochMilliseconds(it.at), it.note) }
        }

    override suspend fun goal(id: Long): SavingsGoal? = dao.goal(id)?.toGoal(dao.total(id))

    override suspend fun saveGoal(id: Long?, name: String, target: Money, deadline: LocalDate?): Long {
        val existing = id?.let { dao.goal(it) }
        return if (existing == null) {
            dao.insertGoal(
                SavingsGoalEntity(
                    name = name,
                    targetPiasters = target.piasters,
                    deadline = deadline?.toEpochDays(),
                    createdAt = clock.now().toEpochMilliseconds(),
                ),
            )
        } else {
            dao.updateGoal(existing.copy(name = name, targetPiasters = target.piasters, deadline = deadline?.toEpochDays()))
            existing.id
        }
    }

    override suspend fun deleteGoal(id: Long) = dao.deleteGoal(id)

    override suspend fun addEntry(goalId: Long, amount: Money, note: String) {
        dao.insertEntry(SavingsEntryEntity(goalId = goalId, amountPiasters = amount.piasters, at = clock.now().toEpochMilliseconds(), note = note))
    }

    override suspend fun deleteEntry(id: Long) = dao.deleteEntry(id)
}

private fun SavingsGoalEntity.toGoal(saved: Long) = SavingsGoal(
    id = id,
    name = name,
    target = Money(targetPiasters),
    deadline = deadline?.let(LocalDate::fromEpochDays),
    saved = Money(saved),
)
