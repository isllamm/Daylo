package app.daylo.feature.medicine.data.repository

import androidx.room3.withWriteTransaction
import app.daylo.core.database.AppDatabase
import app.daylo.core.database.medicine.DoseLogDao
import app.daylo.core.database.medicine.DoseLogEntity
import app.daylo.core.database.medicine.MedicineDao
import app.daylo.core.database.medicine.MedicineEntity
import app.daylo.core.database.medicine.MedicineScheduleEntity
import app.daylo.feature.medicine.domain.model.DoseAnswer
import app.daylo.feature.medicine.domain.model.DoseRecord
import app.daylo.feature.medicine.domain.model.Medicine
import app.daylo.feature.medicine.domain.model.MedicineDraft
import app.daylo.feature.medicine.domain.model.StockChange
import app.daylo.feature.medicine.domain.repository.MedicineRepository
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber

class RoomMedicineRepository(
    private val database: AppDatabase,
    private val medicines: MedicineDao,
    private val doses: DoseLogDao,
) : MedicineRepository {

    override fun observeMedicines(): Flow<List<Medicine>> =
        combine(medicines.observeActive(), medicines.observeSchedules()) { list, schedules ->
            val byMedicine = schedules.groupBy { it.medicineId }
            list.map { it.toDomain(byMedicine[it.id].orEmpty()) }
        }

    override fun observeRecords(from: LocalDate, to: LocalDate): Flow<List<DoseRecord>> =
        doses.observeBetween(from.toEpochDays(), to.toEpochDays()).map { rows -> rows.mapNotNull { it.toDomain() } }

    override fun observeRecordChanges(): Flow<Unit> = doses.observeChanges().map { }

    override suspend fun medicines(): List<Medicine> {
        val byMedicine = medicines.schedules().groupBy { it.medicineId }
        return medicines.active().map { it.toDomain(byMedicine[it.id].orEmpty()) }
    }

    override suspend fun medicine(id: Long): Medicine? =
        medicines.medicine(id)?.takeIf { it.active }?.toDomain(medicines.schedulesOf(id))

    override suspend fun records(from: LocalDate): List<DoseRecord> =
        doses.since(from.toEpochDays()).mapNotNull { it.toDomain() }

    override suspend fun record(medicineId: Long, date: LocalDate, time: LocalTime): DoseRecord? =
        doses.find(medicineId, date.toEpochDays(), time.minuteOfDay)?.toDomain()

    override suspend fun save(id: Long?, draft: MedicineDraft, today: LocalDate, now: Instant): Long =
        database.withWriteTransaction {
            val existing = id?.let { medicines.medicine(it) }
            val medicineId = if (existing == null) {
                medicines.insert(
                    MedicineEntity(
                        name = draft.name,
                        dose = draft.dose,
                        perDose = draft.perDose,
                        stockCount = draft.stock,
                        refillAt = draft.refillAt,
                        startDate = today.toEpochDays(),
                        endDate = draft.endDate?.toEpochDays(),
                        active = true,
                        createdAt = now.toEpochMilliseconds(),
                        strongAlert = draft.strongAlert,
                    ),
                )
            } else {
                medicines.update(
                    existing.copy(
                        name = draft.name,
                        dose = draft.dose,
                        perDose = draft.perDose,
                        stockCount = draft.stock,
                        refillAt = draft.refillAt,
                        endDate = draft.endDate?.toEpochDays() ?: existing.endDate,
                        strongAlert = draft.strongAlert,
                    ),
                )
                existing.id
            }
            medicines.deleteSchedules(medicineId)
            val days = draft.days.toMask()
            medicines.insertSchedules(draft.times.map { MedicineScheduleEntity(medicineId = medicineId, minuteOfDay = it.minuteOfDay, days = days) })
            medicineId
        }

    override suspend fun delete(id: Long) {
        database.withWriteTransaction {
            doses.deleteFor(id)
            medicines.deleteSchedules(id)
            medicines.delete(id)
        }
    }

    override suspend fun answer(medicineId: Long, date: LocalDate, time: LocalTime, answer: DoseAnswer?, now: Instant): StockChange =
        database.withWriteTransaction {
            val medicine = medicines.medicine(medicineId) ?: return@withWriteTransaction StockChange(null, null)
            val previous = doses.find(medicineId, date.toEpochDays(), time.minuteOfDay)
            val wasTaken = previous?.status == TAKEN
            val isTaken = answer == DoseAnswer.Taken
            if (answer == null) {
                previous?.let { doses.delete(it.id) }
            } else {
                doses.put(
                    DoseLogEntity(
                        id = previous?.id ?: 0,
                        medicineId = medicineId,
                        scheduledDate = date.toEpochDays(),
                        scheduledMinute = time.minuteOfDay,
                        status = if (isTaken) TAKEN else SKIPPED,
                        actedAt = now.toEpochMilliseconds(),
                    ),
                )
            }
            when {
                isTaken && !wasTaken -> medicines.changeStock(medicineId, -medicine.perDose)
                wasTaken && !isTaken -> medicines.changeStock(medicineId, medicine.perDose)
            }
            StockChange(before = medicine.stockCount, after = medicines.medicine(medicineId)?.stockCount)
        }

    override suspend fun addStock(id: Long, amount: Int) {
        medicines.changeStock(id, amount)
    }

    private companion object {
        const val TAKEN = "taken"
        const val SKIPPED = "skipped"
        const val EVERY_DAY = 0b111_1111
    }

    private fun MedicineEntity.toDomain(schedules: List<MedicineScheduleEntity>) = Medicine(
        id = id,
        name = name,
        dose = dose,
        times = schedules.map { LocalTime(it.minuteOfDay / 60, it.minuteOfDay % 60) }.distinct().sorted(),
        days = (schedules.firstOrNull()?.days ?: EVERY_DAY).toDays(),
        perDose = perDose,
        stock = stockCount,
        refillAt = refillAt,
        startDate = LocalDate.fromEpochDays(startDate),
        endDate = endDate?.let(LocalDate::fromEpochDays),
        strongAlert = strongAlert,
    )

    private fun DoseLogEntity.toDomain(): DoseRecord? {
        val answer = when (status) {
            TAKEN -> DoseAnswer.Taken
            SKIPPED -> DoseAnswer.Skipped
            else -> return null
        }
        return DoseRecord(
            medicineId = medicineId,
            date = LocalDate.fromEpochDays(scheduledDate),
            time = LocalTime(scheduledMinute / 60, scheduledMinute % 60),
            answer = answer,
            actedAt = Instant.fromEpochMilliseconds(actedAt),
        )
    }
}

private val LocalTime.minuteOfDay: Int get() = hour * 60 + minute

/** Bit 0 is Monday ... bit 6 is Sunday. */
internal fun Set<DayOfWeek>.toMask(): Int = fold(0) { mask, day -> mask or (1 shl (day.isoDayNumber - 1)) }

internal fun Int.toDays(): Set<DayOfWeek> = DayOfWeek.entries.filter { this and (1 shl (it.isoDayNumber - 1)) != 0 }.toSet()
