package app.daylo.feature.medicine.data.api

import app.daylo.core.common.AppClock
import app.daylo.core.common.today
import app.daylo.feature.medicine.api.ActiveMedicineInfo
import app.daylo.feature.medicine.api.MedicineAssistantApi
import app.daylo.feature.medicine.api.MedicineQuickDraft
import app.daylo.feature.medicine.api.MedicineToday
import app.daylo.feature.medicine.api.PlannedDose
import app.daylo.feature.medicine.domain.model.DoseAnswer
import app.daylo.feature.medicine.domain.model.MedicineDraft
import app.daylo.feature.medicine.domain.repository.MedicineRepository
import app.daylo.feature.medicine.domain.usecase.AnswerDoseUseCase
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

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
