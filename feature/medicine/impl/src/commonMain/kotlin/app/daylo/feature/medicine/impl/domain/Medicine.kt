package app.daylo.feature.medicine.impl.domain

import app.daylo.core.common.AppConfig
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus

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
)

data class StockChange(val before: Int?, val after: Int?)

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

/** How a dose looks on screen. */
enum class DoseState { Taken, Skipped, Missed, Due, Upcoming }

data class DoseSlot(val medicine: Medicine, val date: LocalDate, val time: LocalTime, val state: DoseState)

/** Turns medicines and answers into the doses of a day. Pure, so it is unit tested. */
object DoseCalendar {
    fun slotsOn(date: LocalDate, medicines: List<Medicine>, records: List<DoseRecord>, now: LocalDateTime): List<DoseSlot> {
        val answers = records.associateBy { Triple(it.medicineId, it.date, it.time) }
        return medicines
            .flatMap { medicine -> medicine.timesOn(date).map { time -> medicine to time } }
            .sortedWith(compareBy({ it.second }, { it.first.name.lowercase() }))
            .map { (medicine, time) ->
                val answer = answers[Triple(medicine.id, date, time)]?.answer
                DoseSlot(medicine, date, time, state(answer, LocalDateTime(date, time), now))
            }
    }

    fun state(answer: DoseAnswer?, at: LocalDateTime, now: LocalDateTime): DoseState = when {
        answer == DoseAnswer.Taken -> DoseState.Taken
        answer == DoseAnswer.Skipped -> DoseState.Skipped
        at.date < now.date -> DoseState.Missed
        at <= now -> DoseState.Due
        else -> DoseState.Upcoming
    }

    /** The seven days of the week [today] is in. The week starts on Sunday (AppConfig). */
    fun weekOf(today: LocalDate): List<LocalDate> {
        val back = (today.dayOfWeek.ordinal - AppConfig.firstDayOfWeek.ordinal + 7) % 7
        val start = today.minus(back, DateTimeUnit.DAY)
        return (0 until 7).map { start.plus(it, DateTimeUnit.DAY) }
    }

    /** The last seven days, today last. */
    fun lastSevenDays(today: LocalDate): List<LocalDate> = (6 downTo 0).map { today.minus(it, DateTimeUnit.DAY) }
}
