package app.daylo.feature.medicine.domain.model

import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** A medicine with its reminder times. [dose] is the user's own text; [perDose] is how much stock one dose uses. */
data class Medicine(
    val id: Long,
    val name: String,
    val dose: String,
    val times: List<LocalTime>,
    val days: Set<DayOfWeek>,
    val perDose: Int,
    val stock: Int?,
    val refillAt: Int,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val strongAlert: Boolean = false,
) {
    val needsRefill: Boolean get() = stock != null && stock <= refillAt
    val everyDay: Boolean get() = days.size == DayOfWeek.entries.size

    fun timesOn(date: LocalDate): List<LocalTime> {
        val inRange = date >= startDate && (endDate == null || date <= endDate)
        return if (inRange && date.dayOfWeek in days) times.distinct().sorted() else emptyList()
    }
}

enum class DoseAnswer { Taken, Skipped }

data class DoseRecord(
    val medicineId: Long,
    val date: LocalDate,
    val time: LocalTime,
    val answer: DoseAnswer,
    val actedAt: Instant,
)

/** What the add / edit form saves. */
data class MedicineDraft(
    val name: String,
    val dose: String,
    val times: List<LocalTime>,
    val days: Set<DayOfWeek>,
    val perDose: Int,
    val stock: Int?,
    val refillAt: Int,
    val strongAlert: Boolean = false,
    val endDate: LocalDate? = null,
)

data class StockChange(val before: Int?, val after: Int?)

/** How a dose looks on screen. */
enum class DoseState { Taken, Skipped, Missed, Due, Upcoming }

data class DoseSlot(val medicine: Medicine, val date: LocalDate, val time: LocalTime, val state: DoseState)

enum class MedicineError { NameMissing, NoTimes, NoDays, StockMissing }
