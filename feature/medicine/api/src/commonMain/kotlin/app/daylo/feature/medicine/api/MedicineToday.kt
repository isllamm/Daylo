package app.daylo.feature.medicine.api

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** What the user did with a planned dose. [Open] means nothing yet. */
enum class DoseStatus { Taken, Skipped, Open }

/** One planned dose on a day. [dose] is the user's own text, such as "1 tablet". */
data class PlannedDose(
    val medicineId: Long,
    val name: String,
    val dose: String,
    val time: LocalTime,
    val status: DoseStatus,
    val strongAlert: Boolean = false,
)

/** A medicine whose stock is at or below its refill level. */
data class RefillNeeded(val medicineId: Long, val name: String, val left: Int)

data class MedicineDay(
    val date: LocalDate,
    val hasMedicines: Boolean,
    val doses: List<PlannedDose>,
    val refills: List<RefillNeeded>,
)

/** Medicine as Today sees it. The medicine feature provides it; Today never sees how it works. */
interface MedicineToday {
    fun observeDay(date: LocalDate): Flow<MedicineDay>

    suspend fun markTaken(medicineId: Long, date: LocalDate, time: LocalTime)
}
