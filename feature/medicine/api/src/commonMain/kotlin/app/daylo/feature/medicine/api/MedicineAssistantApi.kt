package app.daylo.feature.medicine.api

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Draft used by the Assistant Confirm Card when adding a new medicine. */
data class MedicineQuickDraft(
    val name: String,
    val dose: String,
    val times: List<LocalTime>,
    val days: Set<DayOfWeek>,
    val perDose: Int = 1,
    val stock: Int? = null,
    val refillAt: Int = 5,
    val endDate: LocalDate? = null,
    val strongAlert: Boolean = false,
)

data class ActiveMedicineInfo(
    val id: Long,
    val name: String,
    val dose: String,
    val times: List<LocalTime>,
    val strongAlert: Boolean,
)

data class MedicineAdherenceSummary(
    val from: LocalDate,
    val to: LocalDate,
    val totalPlanned: Int,
    val taken: Int,
    val skipped: Int,
    val missed: Int,
    val adherencePercent: Int,
)

/** Medicine capability exposed to the Assistant feature without leaking domain/data details. */
interface MedicineAssistantApi {
    suspend fun listActive(): List<ActiveMedicineInfo>
    suspend fun todayDoses(date: LocalDate): List<PlannedDose>
    suspend fun adherenceSummary(from: LocalDate, to: LocalDate): MedicineAdherenceSummary
    suspend fun createMedicine(draft: MedicineQuickDraft): Long
    suspend fun markDose(medicineId: Long, date: LocalDate, time: LocalTime, taken: Boolean)
}
