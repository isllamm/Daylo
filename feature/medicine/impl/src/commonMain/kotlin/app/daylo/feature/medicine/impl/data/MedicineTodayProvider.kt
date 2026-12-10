package app.daylo.feature.medicine.impl.data

import app.daylo.feature.medicine.api.DoseStatus
import app.daylo.feature.medicine.api.MedicineDay
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.medicine.api.PlannedDose
import app.daylo.feature.medicine.api.RefillNeeded
import app.daylo.feature.medicine.impl.domain.AnswerDose
import app.daylo.feature.medicine.impl.domain.DoseAnswer
import app.daylo.feature.medicine.impl.domain.MedicineRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** What Today may know about medicine (see the api module). */
@Inject
@ContributesBinding(AppScope::class)
class MedicineTodayProvider(
    private val repository: MedicineRepository,
    private val answerDose: AnswerDose,
) : MedicineToday {
    override fun observeDay(date: LocalDate): Flow<MedicineDay> =
        combine(repository.observeMedicines(), repository.observeRecords(date, date)) { medicines, records ->
            val answers = records.associateBy { it.medicineId to it.time }
            val doses = medicines
                .flatMap { medicine -> medicine.timesOn(date).map { time -> medicine to time } }
                .sortedWith(compareBy({ it.second }, { it.first.name.lowercase() }))
                .map { (medicine, time) ->
                    val status = when (answers[medicine.id to time]?.answer) {
                        DoseAnswer.Taken -> DoseStatus.Taken
                        DoseAnswer.Skipped -> DoseStatus.Skipped
                        null -> DoseStatus.Open
                    }
                    PlannedDose(medicine.id, medicine.name, medicine.dose, time, status)
                }
            MedicineDay(
                date = date,
                hasMedicines = medicines.isNotEmpty(),
                doses = doses,
                refills = medicines.filter { it.needsRefill }.map { RefillNeeded(it.id, it.name, it.stock ?: 0) },
            )
        }

    override suspend fun markTaken(medicineId: Long, date: LocalDate, time: LocalTime) {
        answerDose(medicineId, date, time, DoseAnswer.Taken)
    }
}
