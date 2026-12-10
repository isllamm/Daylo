package app.daylo.feature.medicine.impl.presentation

import app.daylo.feature.medicine.impl.domain.DoseState
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

data class MedicineState(
    val loading: Boolean = true,
    val today: LocalDate? = null,
    val doses: List<DoseItem> = emptyList(),
    val week: List<WeekDay> = emptyList(),
    /** Doses taken this week up to now, out of [weekPlanned]. */
    val weekTaken: Int = 0,
    val weekPlanned: Int = 0,
    val medicines: List<MedicineItem> = emptyList(),
    val notificationsOff: Boolean = false,
)

data class DoseItem(val medicineId: Long, val name: String, val dose: String, val time: LocalTime, val state: DoseState)

data class WeekDay(val date: LocalDate, val isToday: Boolean, val states: List<DoseState>)

data class MedicineItem(
    val id: Long,
    val name: String,
    val dose: String,
    val times: List<LocalTime>,
    val days: Set<DayOfWeek>,
    val stock: Int?,
    val needsRefill: Boolean,
)

sealed interface MedicineIntent {
    data object Refresh : MedicineIntent
    data class Take(val medicineId: Long, val time: LocalTime) : MedicineIntent
    data class Skip(val medicineId: Long, val time: LocalTime) : MedicineIntent
    data class Undo(val medicineId: Long, val time: LocalTime) : MedicineIntent
    data class Open(val medicineId: Long) : MedicineIntent
    data object Add : MedicineIntent
    data object TurnOnNotifications : MedicineIntent
}

sealed interface MedicineEffect {
    data class Open(val medicineId: Long) : MedicineEffect
    data object Add : MedicineEffect
    data class Taken(val name: String) : MedicineEffect
}
