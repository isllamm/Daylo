package app.daylo.feature.medicine.domain.rules

import app.daylo.core.common.AppConfig
import app.daylo.feature.medicine.domain.model.DoseAnswer
import app.daylo.feature.medicine.domain.model.DoseRecord
import app.daylo.feature.medicine.domain.model.DoseSlot
import app.daylo.feature.medicine.domain.model.DoseState
import app.daylo.feature.medicine.domain.model.Medicine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus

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
