package app.daylo.feature.medicine.impl.domain

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import dev.zacsweers.metro.Inject
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Sends the "refill soon" notification. */
interface RefillAlert {
    suspend fun send(medicine: Medicine)
}

/**
 * Marks a dose taken or skipped, or clears the answer ([answer] null).
 * Taking a dose uses stock; when the stock reaches the refill level, one notification goes out.
 */
@Inject
class AnswerDose(
    private val repository: MedicineRepository,
    private val clock: AppClock,
    private val refillAlert: RefillAlert,
) {
    suspend operator fun invoke(medicineId: Long, date: LocalDate, time: LocalTime, answer: DoseAnswer?) {
        val change = repository.answer(medicineId, date, time, answer, clock.now())
        val medicine = repository.medicine(medicineId) ?: return
        val before = change.before
        val after = change.after
        if (before != null && after != null && before > medicine.refillAt && after <= medicine.refillAt) {
            refillAlert.send(medicine)
        }
    }
}

enum class MedicineError { NameMissing, NoTimes, NoDays, StockMissing }

/** Checks and saves the add / edit form. Returns the problems, or none when it saved. */
@Inject
class SaveMedicine(
    private val repository: MedicineRepository,
    private val clock: AppClock,
) {
    fun check(draft: MedicineDraft, trackStock: Boolean): Set<MedicineError> = buildSet {
        if (draft.name.isBlank()) add(MedicineError.NameMissing)
        if (draft.times.isEmpty()) add(MedicineError.NoTimes)
        if (draft.days.isEmpty()) add(MedicineError.NoDays)
        if (trackStock && draft.stock == null) add(MedicineError.StockMissing)
    }

    suspend operator fun invoke(id: Long?, draft: MedicineDraft, trackStock: Boolean): Set<MedicineError> {
        val clean = draft.copy(
            name = draft.name.trim(),
            dose = draft.dose.trim(),
            times = draft.times.distinct().sorted(),
            stock = if (trackStock) draft.stock else null,
            perDose = draft.perDose.coerceAtLeast(1),
            refillAt = draft.refillAt.coerceAtLeast(0),
        )
        val errors = check(clean, trackStock)
        if (errors.isEmpty()) repository.save(id, clean, clock.today(), clock.now())
        return errors
    }
}

@Inject
class DeleteMedicine(private val repository: MedicineRepository) {
    suspend operator fun invoke(id: Long) = repository.delete(id)
}

@Inject
class AddStock(private val repository: MedicineRepository) {
    suspend operator fun invoke(id: Long, amount: Int) {
        if (amount > 0) repository.addStock(id, amount)
    }
}
