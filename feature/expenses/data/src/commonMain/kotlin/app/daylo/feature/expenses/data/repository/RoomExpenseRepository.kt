package app.daylo.feature.expenses.data.repository

import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.database.category.CategoryDao
import app.daylo.core.database.category.CategoryEntity
import app.daylo.core.database.expense.ExpenseDao
import app.daylo.core.database.expense.ExpenseEntity
import app.daylo.core.database.seed.DatabaseSeeder
import app.daylo.feature.expenses.domain.model.Category
import app.daylo.feature.expenses.domain.model.Expense
import app.daylo.feature.expenses.domain.repository.ExpenseRepository
import app.daylo.feature.expenses.domain.repository.ReceiptPhotos
import app.daylo.feature.expenses.domain.rules.BuiltInCategories
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

class RoomExpenseRepository(
    private val expenses: ExpenseDao,
    private val categories: CategoryDao,
    private val seeder: BuiltInCategorySeeder,
    private val photos: ReceiptPhotos,
    private val clock: AppClock,
) : ExpenseRepository {
    private val seedLock = Mutex()
    private var seeded = false

    /** Adds the built-in categories once per app run. A restored backup runs the seeder again by itself. */
    private suspend fun ensureBuiltIns() = seedLock.withLock {
        if (seeded) return@withLock
        seeder.seed()
        seeded = true
    }

    override fun observeCategories(): Flow<List<Category>> = flow {
        ensureBuiltIns()
        emitAll(categories.observeAll().map { rows -> rows.map { it.toCategory() } })
    }

    override fun observeMonth(month: YearMonth): Flow<List<Expense>> =
        expenses.observeBetween(month.firstDay.toEpochDays(), month.lastDay.toEpochDays())
            .map { rows -> rows.map { it.toExpense() } }

    override fun observeTotal(month: YearMonth): Flow<Money> =
        expenses.observeTotalBetween(month.firstDay.toEpochDays(), month.lastDay.toEpochDays()).map(::Money)

    override suspend fun expense(id: Long): Expense? = expenses.byId(id)?.toExpense()

    override suspend fun lastCategoryId(): Long? = expenses.lastCategoryId()

    override suspend fun save(id: Long?, amount: Money, categoryId: Long, note: String, date: LocalDate, receipt: String?): Long {
        val existing = id?.let { expenses.byId(it) }
        return if (existing == null) {
            expenses.insert(
                ExpenseEntity(
                    amountPiasters = amount.piasters,
                    categoryId = categoryId,
                    note = note,
                    date = date.toEpochDays(),
                    billId = null,
                    createdAt = clock.now().toEpochMilliseconds(),
                    receipt = receipt,
                ),
            )
        } else {
            expenses.update(
                existing.copy(amountPiasters = amount.piasters, categoryId = categoryId, note = note, date = date.toEpochDays(), receipt = receipt),
            )
            existing.id
        }
    }

    override suspend fun delete(id: Long) {
        val receipt = expenses.byId(id)?.receipt
        expenses.delete(id)
        receipt?.let { photos.delete(it) }
    }

    override suspend fun addCategory(name: String, colorArgb: Long): Long {
        ensureBuiltIns()
        return categories.insert(
            CategoryEntity(key = null, name = name, icon = "custom", colorArgb = colorArgb, sortOrder = categories.maxSortOrder() + 1),
        )
    }

    override suspend fun addBillPayment(billId: Long, amount: Money, note: String, date: LocalDate): Long {
        ensureBuiltIns()
        val bills = categories.byKey(BuiltInCategories.BILLS)?.id ?: run {
            seeder.seed()
            categories.byKey(BuiltInCategories.BILLS)?.id
        }
        return expenses.insert(
            ExpenseEntity(
                amountPiasters = amount.piasters,
                categoryId = bills,
                note = note,
                date = date.toEpochDays(),
                billId = billId,
                createdAt = clock.now().toEpochMilliseconds(),
            ),
        )
    }
}

private fun CategoryEntity.toCategory() = Category(id, key, name, colorArgb)

private fun ExpenseEntity.toExpense() = Expense(
    id = id,
    amount = Money(amountPiasters),
    categoryId = categoryId,
    note = note,
    date = LocalDate.fromEpochDays(date),
    billId = billId,
    receipt = receipt,
)

/** The built-in categories (Food, Transport, …). Ones already there are left alone. */
class BuiltInCategorySeeder(private val categories: CategoryDao) : DatabaseSeeder {
    override suspend fun seed() {
        categories.insertMissing(
            BuiltInCategories.all.mapIndexed { index, seed ->
                CategoryEntity(key = seed.key, name = seed.englishName, icon = seed.key, colorArgb = seed.colorArgb, sortOrder = index)
            },
        )
    }
}
