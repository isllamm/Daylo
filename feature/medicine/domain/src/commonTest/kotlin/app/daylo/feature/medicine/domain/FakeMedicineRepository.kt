package app.daylo.feature.medicine.domain

import app.daylo.feature.medicine.domain.model.DoseAnswer
import app.daylo.feature.medicine.domain.model.DoseRecord
import app.daylo.feature.medicine.domain.model.Medicine
import app.daylo.feature.medicine.domain.model.MedicineDraft
import app.daylo.feature.medicine.domain.model.StockChange
import app.daylo.feature.medicine.domain.repository.MedicineRepository
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Keeps everything in memory and follows the same stock rules as the Room repository. */
class FakeMedicineRepository : MedicineRepository {
    val medicines = MutableStateFlow<List<Medicine>>(emptyList())
    val records = MutableStateFlow<List<DoseRecord>>(emptyList())
    private var nextId = 1L

    fun add(
        name: String,
        times: List<LocalTime> = listOf(LocalTime(8, 0)),
        stock: Int? = null,
        refillAt: Int = 5,
        perDose: Int = 1,
        start: LocalDate = LocalDate(2026, 1, 1),
    ): Medicine {
        val medicine = Medicine(nextId++, name, "", times, DayOfWeek.entries.toSet(), perDose, stock, refillAt, start, null)
        medicines.update { it + medicine }
        return medicine
    }

    override fun observeMedicines(): Flow<List<Medicine>> = medicines
    override fun observeRecords(from: LocalDate, to: LocalDate): Flow<List<DoseRecord>> =
        records.map { list -> list.filter { it.date in from..to } }
    override fun observeRecordChanges(): Flow<Unit> = records.map { }

    override suspend fun medicines(): List<Medicine> = medicines.value
    override suspend fun medicine(id: Long): Medicine? = medicines.value.firstOrNull { it.id == id }
    override suspend fun records(from: LocalDate): List<DoseRecord> = records.value.filter { it.date >= from }
    override suspend fun record(medicineId: Long, date: LocalDate, time: LocalTime): DoseRecord? =
        records.value.firstOrNull { it.medicineId == medicineId && it.date == date && it.time == time }

    override suspend fun save(id: Long?, draft: MedicineDraft, today: LocalDate, now: Instant): Long {
        val existing = id?.let { medicine(it) }
        val saved = Medicine(
            id = existing?.id ?: nextId++,
            name = draft.name,
            dose = draft.dose,
            times = draft.times,
            days = draft.days,
            perDose = draft.perDose,
            stock = draft.stock,
            refillAt = draft.refillAt,
            startDate = existing?.startDate ?: today,
            endDate = null,
            strongAlert = draft.strongAlert,
        )
        medicines.update { list -> list.filter { it.id != saved.id } + saved }
        return saved.id
    }

    override suspend fun delete(id: Long) {
        medicines.update { list -> list.filter { it.id != id } }
        records.update { list -> list.filter { it.medicineId != id } }
    }

    override suspend fun answer(medicineId: Long, date: LocalDate, time: LocalTime, answer: DoseAnswer?, now: Instant): StockChange {
        val medicine = medicine(medicineId) ?: return StockChange(null, null)
        val previous = record(medicineId, date, time)
        records.update { list ->
            val others = list.filter { it != previous }
            if (answer == null) others else others + DoseRecord(medicineId, date, time, answer, now)
        }
        val wasTaken = previous?.answer == DoseAnswer.Taken
        val isTaken = answer == DoseAnswer.Taken
        val change = when {
            isTaken && !wasTaken -> -medicine.perDose
            wasTaken && !isTaken -> medicine.perDose
            else -> 0
        }
        if (change != 0) addStock(medicineId, change)
        return StockChange(medicine.stock, medicine(medicineId)?.stock)
    }

    override suspend fun addStock(id: Long, amount: Int) {
        medicines.update { list ->
            list.map { if (it.id == id && it.stock != null) it.copy(stock = (it.stock + amount).coerceAtLeast(0)) else it }
        }
    }
}
