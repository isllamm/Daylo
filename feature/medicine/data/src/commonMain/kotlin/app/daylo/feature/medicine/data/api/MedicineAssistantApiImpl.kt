package app.daylo.feature.medicine.data.api

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.feature.medicine.api.ActiveMedicineInfo
import app.daylo.feature.medicine.api.MedicineAdherenceSummary
import app.daylo.feature.medicine.api.MedicineAssistantApi
import app.daylo.feature.medicine.api.MedicineQuickDraft
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.medicine.api.PlannedDose
import app.daylo.feature.medicine.domain.model.DoseAnswer
import app.daylo.feature.medicine.domain.model.MedicineDraft
import app.daylo.feature.medicine.domain.repository.MedicineRepository
import app.daylo.feature.medicine.domain.usecase.AnswerDoseUseCase
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

class MedicineAssistantApiImpl(
    private val repository: MedicineRepository,
    private val medicineToday: MedicineToday,
    private val answerDose: AnswerDoseUseCase,
    private val clock: AppClock,
) : MedicineAssistantApi {

    override suspend fun listActive(): List<ActiveMedicineInfo> =
        repository.medicines().map { med ->
            ActiveMedicineInfo(
                id = med.id,
                name = med.name,
                dose = med.dose,
                times = med.times,
                strongAlert = med.strongAlert,
            )
        }

    override suspend fun todayDoses(date: LocalDate): List<PlannedDose> =
        medicineToday.observeDay(date).first().doses

    override suspend fun adherenceSummary(from: LocalDate, to: LocalDate): MedicineAdherenceSummary {
        if (to < from) return MedicineAdherenceSummary(from, to, 0, 0, 0, 0, 100)
        val meds = repository.medicines()
        val records = repository.observeRecords(from, to).first()
            .associate { Triple(it.medicineId, it.date, it.time) to it.answer }
        var totalPlanned = 0
        var taken = 0
        var skipped = 0
        var day = from
        while (day <= to) {
            for (med in meds) {
                for (time in med.timesOn(day)) {
                    totalPlanned++
                    when (records[Triple(med.id, day, time)]) {
                        DoseAnswer.Taken -> taken++
                        DoseAnswer.Skipped -> skipped++
                        null -> Unit
                    }
                }
            }
            day = day.plus(DatePeriod(days = 1))
        }
        val missed = (totalPlanned - taken - skipped).coerceAtLeast(0)
        val percent = if (totalPlanned == 0) 100 else (taken * 100) / totalPlanned
        return MedicineAdherenceSummary(from, to, totalPlanned, taken, skipped, missed, percent)
    }

    override suspend fun createMedicine(draft: MedicineQuickDraft): Long {
        val cleanTimes = draft.times.distinct().sorted()
        val domainDraft = MedicineDraft(
            name = draft.name.trim(),
            dose = draft.dose.trim(),
            times = cleanTimes,
            days = draft.days,
            perDose = draft.perDose.coerceAtLeast(1),
            stock = draft.stock,
            refillAt = draft.refillAt.coerceAtLeast(0),
            strongAlert = draft.strongAlert,
            endDate = draft.endDate,
        )
        return repository.save(id = null, draft = domainDraft, today = clock.today(), now = clock.now())
    }

    override suspend fun markDose(medicineId: Long, date: LocalDate, time: LocalTime, taken: Boolean) {
        val answer = if (taken) DoseAnswer.Taken else DoseAnswer.Skipped
        answerDose(medicineId, date, time, answer)
    }
}
