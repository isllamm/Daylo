package app.daylo.feature.bills.impl.data

import androidx.room3.withWriteTransaction
import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.database.AppDatabase
import app.daylo.core.database.bill.BillDao
import app.daylo.core.database.bill.BillEntity
import app.daylo.feature.bills.api.BillDue
import app.daylo.feature.bills.api.BillsToday
import app.daylo.feature.bills.impl.domain.Bill
import app.daylo.feature.bills.impl.domain.BillCycle
import app.daylo.feature.bills.impl.domain.BillDates
import app.daylo.feature.bills.impl.domain.BillDraft
import app.daylo.feature.bills.impl.domain.BillKind
import app.daylo.feature.bills.impl.domain.BillRepository
import app.daylo.feature.bills.impl.domain.MarkBillPaid
import app.daylo.feature.expenses.api.ExpenseRecorder
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class RoomBillRepository(
    private val database: AppDatabase,
    private val bills: BillDao,
    private val expenses: ExpenseRecorder,
    private val clock: AppClock,
) : BillRepository {
    override fun observeAll(): Flow<List<Bill>> = bills.observeAll().map { rows -> rows.map { it.toBill() } }

    override suspend fun bill(id: Long): Bill? = bills.byId(id)?.toBill()

    override suspend fun active(): List<Bill> = bills.active().map { it.toBill() }

    override suspend fun save(id: Long?, draft: BillDraft): Long {
        val existing = id?.let { bills.byId(it) }
        val row = BillEntity(
            id = existing?.id ?: 0,
            name = draft.name,
            amountPiasters = draft.amount?.piasters ?: 0,
            kind = draft.kind.code,
            cycle = draft.cycle.code,
            everyDays = draft.everyDays,
            // A new due date sets the day of the month it comes back on.
            anchorDay = if (existing != null && existing.nextDue == draft.nextDue.toEpochDays()) existing.anchorDay else draft.nextDue.day,
            nextDue = draft.nextDue.toEpochDays(),
            remindDaysBefore = draft.remindDaysBefore,
            remindMinute = draft.remindAt.hour * 60 + draft.remindAt.minute,
            active = draft.active,
            createdAt = existing?.createdAt ?: clock.now().toEpochMilliseconds(),
        )
        return if (existing == null) {
            bills.insert(row)
        } else {
            bills.update(row)
            row.id
        }
    }

    override suspend fun delete(id: Long) = bills.delete(id)

    override suspend fun markPaid(id: Long, paidOn: LocalDate): Bill? = database.withWriteTransaction {
        val bill = bills.byId(id)?.toBill() ?: return@withWriteTransaction null
        expenses.recordBillPayment(bill.id, bill.amount, bill.name, paidOn)
        bills.update(bills.byId(id)!!.copy(nextDue = BillDates.next(bill).toEpochDays()))
        bill
    }
}

private val BillKind.code: String get() = if (this == BillKind.Subscription) "subscription" else "bill"

private val BillCycle.code: String
    get() = when (this) {
        BillCycle.Weekly -> "weekly"
        BillCycle.Monthly -> "monthly"
        BillCycle.Yearly -> "yearly"
        BillCycle.EveryDays -> "days"
    }

private fun BillEntity.toBill() = Bill(
    id = id,
    name = name,
    amount = Money(amountPiasters),
    kind = if (kind == "subscription") BillKind.Subscription else BillKind.Bill,
    cycle = BillCycle.entries.firstOrNull { it.code == cycle } ?: BillCycle.Monthly,
    everyDays = everyDays,
    anchorDay = anchorDay,
    nextDue = LocalDate.fromEpochDays(nextDue),
    remindDaysBefore = remindDaysBefore,
    remindAt = LocalTime(remindMinute / 60, remindMinute % 60),
    active = active,
)

@Inject
@ContributesBinding(AppScope::class)
class BillsTodayProvider(
    private val repository: BillRepository,
    private val markBillPaid: MarkBillPaid,
) : BillsToday {
    override fun observeDue(until: LocalDate): Flow<List<BillDue>> = repository.observeAll().map { bills ->
        bills.filter { it.active && it.nextDue <= until }
            .sortedBy { it.nextDue }
            .map { BillDue(it.id, it.name, it.amount, it.nextDue) }
    }

    override suspend fun markPaid(billId: Long) {
        markBillPaid(billId)
    }
}
