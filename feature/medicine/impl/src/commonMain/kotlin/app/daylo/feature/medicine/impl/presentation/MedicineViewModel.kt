package app.daylo.feature.medicine.impl.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.localNow
import app.daylo.core.reminders.NotificationAccess
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.medicine.impl.domain.AnswerDose
import app.daylo.feature.medicine.impl.domain.DoseAnswer
import app.daylo.feature.medicine.impl.domain.DoseCalendar
import app.daylo.feature.medicine.impl.domain.DoseRecord
import app.daylo.feature.medicine.impl.domain.DoseState
import app.daylo.feature.medicine.impl.domain.Medicine
import app.daylo.feature.medicine.impl.domain.MedicineRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class MedicineViewModel(
    private val repository: MedicineRepository,
    private val answerDose: AnswerDose,
    private val clock: AppClock,
    private val notifications: NotificationAccess,
) : MviViewModel<MedicineState, MedicineIntent, MedicineEffect>(MedicineState()) {

    /** Bumped on Refresh, so "due" and "missed" follow the clock and a new day starts at midnight. */
    private val tick = MutableStateFlow(0)

    init {
        observe()
        onIntent(MedicineIntent.Refresh)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observe() {
        viewModelScope.launch {
            tick.flatMapLatest {
                val today = clock.localNow().date
                val week = DoseCalendar.weekOf(today)
                combine(repository.observeMedicines(), repository.observeRecords(week.first(), week.last())) { medicines, records ->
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
                medicines = medicines.map { MedicineItem(it.id, it.name, it.dose, it.times, it.days, it.stock, it.needsRefill) },
            )
        }
    }

    override suspend fun handle(intent: MedicineIntent) {
        when (intent) {
            MedicineIntent.Refresh -> {
                tick.value++
                reduce { copy(notificationsOff = false) }
                val allowed = notifications.isAllowed()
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
                val allowed = notifications.request(openSettingsIfBlocked = true)
                reduce { copy(notificationsOff = !allowed) }
            }
        }
    }

    private suspend fun answer(medicineId: Long, time: LocalTime, answer: DoseAnswer?) {
        val today = state.value.today ?: clock.localNow().date
        answerDose(medicineId, today, time, answer)
    }
}
