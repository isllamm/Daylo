package app.daylo.feature.medicine.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.localNow
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.medicine.domain.model.DoseAnswer
import app.daylo.feature.medicine.domain.model.DoseRecord
import app.daylo.feature.medicine.domain.model.DoseState
import app.daylo.feature.medicine.domain.model.Medicine
import app.daylo.feature.medicine.domain.rules.DoseCalendar
import app.daylo.feature.medicine.domain.usecase.AnswerDoseUseCase
import app.daylo.feature.medicine.domain.usecase.CheckMedicineNotificationsUseCase
import app.daylo.feature.medicine.domain.usecase.ObserveDoseRecordsUseCase
import app.daylo.feature.medicine.domain.usecase.ObserveMedicinesUseCase
import app.daylo.feature.medicine.domain.usecase.RequestMedicineNotificationsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class MedicineStore(
    private val observeMedicines: ObserveMedicinesUseCase,
    private val observeDoseRecords: ObserveDoseRecordsUseCase,
    private val answerDose: AnswerDoseUseCase,
    private val checkNotifications: CheckMedicineNotificationsUseCase,
    private val requestNotifications: RequestMedicineNotificationsUseCase,
    private val clock: AppClock,
) : BaseUdfStore<MedicineState, MedicineIntent, MedicineEffect>(MedicineState()) {

    /** Bumped on Refresh, so "due" and "missed" follow the clock and a new day starts at midnight. */
    private val tick = MutableStateFlow(0)

    override fun onStart(scope: CoroutineScope) {
        observe(scope)
        onIntent(MedicineIntent.Refresh)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observe(scope: CoroutineScope) {
        scope.launch {
            tick.flatMapLatest {
                val today = clock.localNow().date
                val week = DoseCalendar.weekOf(today)
                combine(observeMedicines(), observeDoseRecords(week.first(), week.last())) { medicines, records ->
                    medicines to records
                }
            }.collect { (medicines, records) -> show(medicines, records, clock.localNow()) }
        }
    }

    private fun show(medicines: List<Medicine>, records: List<DoseRecord>, now: LocalDateTime) {
        val today = now.date
        val week = DoseCalendar.weekOf(today).map { date ->
            WeekDay(date, date == today, DoseCalendar.slotsOn(date, medicines, records, now).map { it.state })
        }
        val sofar = week.filter { it.date <= today }.flatMap { it.states }
        reduce {
            copy(
                loading = false,
                today = today,
                doses = DoseCalendar.slotsOn(today, medicines, records, now).map {
                    DoseItem(it.medicine.id, it.medicine.name, it.medicine.dose, it.time, it.state)
                },
                week = week,
                weekTaken = sofar.count { it == DoseState.Taken },
                weekPlanned = sofar.count { it != DoseState.Upcoming },
                medicines = medicines.map { MedicineItem(it.id, it.name, it.dose, it.times, it.days, it.stock, it.needsRefill, it.strongAlert) },
            )
        }
    }

    override suspend fun handle(intent: MedicineIntent) {
        when (intent) {
            MedicineIntent.Refresh -> {
                tick.value++
                reduce { copy(notificationsOff = false) }
                val allowed = checkNotifications()
                reduce { copy(notificationsOff = !allowed) }
            }
            is MedicineIntent.Take -> {
                answer(intent.medicineId, intent.time, DoseAnswer.Taken)
                state.value.medicines.firstOrNull { it.id == intent.medicineId }?.let { send(MedicineEffect.Taken(it.name)) }
            }
            is MedicineIntent.Skip -> answer(intent.medicineId, intent.time, DoseAnswer.Skipped)
            is MedicineIntent.Undo -> answer(intent.medicineId, intent.time, null)
            is MedicineIntent.Open -> send(MedicineEffect.Open(intent.medicineId))
            MedicineIntent.Add -> send(MedicineEffect.Add)
            MedicineIntent.TurnOnNotifications -> {
                val allowed = requestNotifications(openSettingsIfBlocked = true)
                reduce { copy(notificationsOff = !allowed) }
            }
        }
    }

    private suspend fun answer(medicineId: Long, time: LocalTime, answer: DoseAnswer?) {
        val today = state.value.today ?: clock.localNow().date
        answerDose(medicineId, today, time, answer)
    }
}

class MedicineViewModel(store: MedicineStore) :
    UdfViewModel<MedicineState, MedicineIntent, MedicineEffect>(store)
