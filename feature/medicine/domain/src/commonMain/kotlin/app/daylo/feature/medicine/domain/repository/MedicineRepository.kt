package app.daylo.feature.medicine.domain.repository

import app.daylo.feature.medicine.domain.model.DoseAnswer
import app.daylo.feature.medicine.domain.model.DoseRecord
import app.daylo.feature.medicine.domain.model.Medicine
import app.daylo.feature.medicine.domain.model.MedicineDraft
import app.daylo.feature.medicine.domain.model.StockChange
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

interface MedicineRepository {
    fun observeMedicines(): Flow<List<Medicine>>
    fun observeRecords(from: LocalDate, to: LocalDate): Flow<List<DoseRecord>>

    /** Emits whenever a dose answer changes anywhere. */
    fun observeRecordChanges(): Flow<Unit>

    suspend fun medicines(): List<Medicine>
    suspend fun medicine(id: Long): Medicine?
    suspend fun records(from: LocalDate): List<DoseRecord>
    suspend fun record(medicineId: Long, date: LocalDate, time: LocalTime): DoseRecord?

    /** Creates ([id] null) or updates a medicine and returns its id. */
    suspend fun save(id: Long?, draft: MedicineDraft, today: LocalDate, now: Instant): Long
    suspend fun delete(id: Long)

    /** Sets the answer for one dose ([answer] null clears it) and moves the stock to match, in one transaction. */
    suspend fun answer(medicineId: Long, date: LocalDate, time: LocalTime, answer: DoseAnswer?, now: Instant): StockChange
    suspend fun addStock(id: Long, amount: Int)
}

/** Sends the "refill soon" notification. */
interface RefillAlert {
    suspend fun send(medicine: Medicine)
}

/** Checks and requests notification permission for medicine reminders. */
interface MedicineNotificationGateway {
    suspend fun isAllowed(): Boolean
    suspend fun request(openSettingsIfBlocked: Boolean): Boolean
}
