package app.daylo.feature.medicine.domain.usecase

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.feature.medicine.domain.model.DoseAnswer
import app.daylo.feature.medicine.domain.model.DoseRecord
import app.daylo.feature.medicine.domain.model.Medicine
import app.daylo.feature.medicine.domain.model.MedicineDraft
import app.daylo.feature.medicine.domain.model.MedicineError
import app.daylo.feature.medicine.domain.repository.MedicineNotificationGateway
import app.daylo.feature.medicine.domain.repository.MedicineRepository
import app.daylo.feature.medicine.domain.repository.RefillAlert
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class ObserveMedicinesUseCase(private val repository: MedicineRepository) {
    operator fun invoke(): Flow<List<Medicine>> = repository.observeMedicines()
}

class ObserveDoseRecordsUseCase(private val repository: MedicineRepository) {
    operator fun invoke(from: LocalDate, to: LocalDate): Flow<List<DoseRecord>> = repository.observeRecords(from, to)
}

class GetMedicineUseCase(private val repository: MedicineRepository) {
    suspend operator fun invoke(id: Long): Medicine? = repository.medicine(id)
}

/**
 * Marks a dose taken or skipped, or clears the answer ([answer] null).
 * Taking a dose uses stock; when the stock reaches the refill level, one notification goes out.
 */
class AnswerDoseUseCase(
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

/** Checks and saves the add / edit form. Returns the problems, or none when it saved. */
class SaveMedicineUseCase(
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

class DeleteMedicineUseCase(private val repository: MedicineRepository) {
    suspend operator fun invoke(id: Long) = repository.delete(id)
}

class AddStockUseCase(private val repository: MedicineRepository) {
    suspend operator fun invoke(id: Long, amount: Int) {
        if (amount > 0) repository.addStock(id, amount)
    }
}

class CheckMedicineNotificationsUseCase(private val gateway: MedicineNotificationGateway) {
    suspend operator fun invoke(): Boolean = gateway.isAllowed()
}

class RequestMedicineNotificationsUseCase(private val gateway: MedicineNotificationGateway) {
    suspend operator fun invoke(openSettingsIfBlocked: Boolean): Boolean = gateway.request(openSettingsIfBlocked)
}
