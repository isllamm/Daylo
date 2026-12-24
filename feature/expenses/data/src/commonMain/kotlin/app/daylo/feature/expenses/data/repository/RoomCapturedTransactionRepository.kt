package app.daylo.feature.expenses.data.repository

import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.database.category.CategoryDao
import app.daylo.core.database.expense.CapturedTransactionDao
import app.daylo.core.database.expense.CapturedTransactionEntity
import app.daylo.feature.expenses.domain.model.CapturedTransaction
import app.daylo.feature.expenses.domain.model.ParsedBankNotification
import app.daylo.feature.expenses.domain.repository.CapturedTransactionRepository
import app.daylo.feature.expenses.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

class RoomCapturedTransactionRepository(
    private val dao: CapturedTransactionDao,
    private val categories: CategoryDao,
    private val expenseRepository: ExpenseRepository,
    private val seeder: BuiltInCategorySeeder,
    private val clock: AppClock,
) : CapturedTransactionRepository {

    override fun observePending(): Flow<List<CapturedTransaction>> =
        dao.observePending().map { rows ->
            rows.map { row ->
                CapturedTransaction(
                    id = row.id,
                    provider = row.provider,
                    merchant = row.merchant,
                    amount = Money(row.amountPiasters),
                    suggestedCategoryKey = row.suggestedCategoryKey,
                    date = LocalDate.fromEpochDays(row.date),
                    capturedAtMillis = row.capturedAt,
                )
            }
        }

    override suspend fun enqueue(parsed: ParsedBankNotification, date: LocalDate): Long =
        dao.insertIgnore(
            CapturedTransactionEntity(
                dedupeKey = parsed.dedupeKey,
                provider = parsed.provider,
                merchant = parsed.merchant,
                amountPiasters = parsed.amount.piasters,
                suggestedCategoryKey = parsed.suggestedCategoryKey,
                date = date.toEpochDays(),
                capturedAt = clock.now().toEpochMilliseconds(),
                status = CapturedTransactionEntity.STATUS_PENDING,
            ),
        )

    override suspend fun confirm(id: Long): Boolean {
        val pending = dao.byId(id) ?: return false
        if (pending.status != CapturedTransactionEntity.STATUS_PENDING) return false
        seeder.seed()
        val categoryId = categories.byKey(pending.suggestedCategoryKey)?.id
            ?: categories.observeAll().first().firstOrNull()?.id
            ?: return false
        val note = if (pending.merchant.equals(pending.provider, ignoreCase = true)) {
            pending.provider
        } else {
            "${pending.merchant} (${pending.provider})"
        }
        expenseRepository.save(
            id = null,
            amount = Money(pending.amountPiasters),
            categoryId = categoryId,
            note = note,
            date = LocalDate.fromEpochDays(pending.date),
            receipt = null,
        )
        dao.updateStatus(id, CapturedTransactionEntity.STATUS_CONFIRMED)
        return true
    }

    override suspend fun dismiss(id: Long) {
        dao.updateStatus(id, CapturedTransactionEntity.STATUS_DISMISSED)
    }
}
