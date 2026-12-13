package app.daylo.feature.medicine.presentation

import app.daylo.feature.medicine.domain.model.DoseState
import app.daylo.feature.medicine.domain.model.Medicine
import app.daylo.feature.medicine.domain.model.MedicineError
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
    val strongAlert: Boolean = false,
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

data class MedicineDetailState(
    val loading: Boolean = true,
    /** Null once loaded means it was deleted. */
    val medicine: Medicine? = null,
    /** Newest day first. Days without planned doses are left out. */
    val history: List<HistoryDay> = emptyList(),
    val confirmDelete: Boolean = false,
)

data class HistoryDay(val date: LocalDate, val doses: List<HistoryDose>)

data class HistoryDose(val time: LocalTime, val state: DoseState)

sealed interface MedicineDetailIntent {
    data class AddStock(val amount: Int) : MedicineDetailIntent
    data object Edit : MedicineDetailIntent
    data object AskDelete : MedicineDetailIntent
    data object CancelDelete : MedicineDetailIntent
    data object ConfirmDelete : MedicineDetailIntent
    data object Back : MedicineDetailIntent
}

sealed interface MedicineDetailEffect {
    data class Edit(val medicineId: Long) : MedicineDetailEffect
    data object Close : MedicineDetailEffect
}

data class MedicineEditState(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    /** Changes when a saved medicine finishes loading, so the text boxes start with its text. */
    val formVersion: Int = 0,
    val name: String = "",
    val dose: String = "",
    val times: List<LocalTime> = listOf(LocalTime(8, 0)),
    val expandedTime: Int? = null,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val trackStock: Boolean = false,
    val stock: Int? = null,
    val perDose: Int = 1,
    val refillAt: Int = 5,
    val strongAlert: Boolean = false,
    /** Shown only after the first Save tap. */
    val errors: Set<MedicineError> = emptySet(),
    val saving: Boolean = false,
)

sealed interface MedicineEditIntent {
    data class Name(val text: String) : MedicineEditIntent
    data class Dose(val text: String) : MedicineEditIntent
    data class ExpandTime(val index: Int?) : MedicineEditIntent
    data class ChangeTime(val index: Int, val time: LocalTime) : MedicineEditIntent
    data object AddTime : MedicineEditIntent
    data class RemoveTime(val index: Int) : MedicineEditIntent
    data class ToggleDay(val day: DayOfWeek) : MedicineEditIntent
    data class TrackStock(val on: Boolean) : MedicineEditIntent
    data class Stock(val count: Int?) : MedicineEditIntent
    data class PerDose(val count: Int) : MedicineEditIntent
    data class RefillAt(val count: Int) : MedicineEditIntent
    data class StrongAlert(val on: Boolean) : MedicineEditIntent
    data object Save : MedicineEditIntent
    data object Back : MedicineEditIntent
}

sealed interface MedicineEditEffect {
    data object Done : MedicineEditEffect
}
