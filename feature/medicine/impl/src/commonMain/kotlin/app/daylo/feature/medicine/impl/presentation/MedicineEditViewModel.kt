package app.daylo.feature.medicine.impl.presentation

import androidx.lifecycle.viewModelScope
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.medicine.impl.domain.MedicineDraft
import app.daylo.feature.medicine.impl.domain.MedicineError
import app.daylo.feature.medicine.impl.domain.MedicineRepository
import app.daylo.feature.medicine.impl.domain.SaveMedicine
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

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
    data object Save : MedicineEditIntent
    data object Back : MedicineEditIntent
}

sealed interface MedicineEditEffect {
    data object Done : MedicineEditEffect
}

/** Add ([medicineId] null) or edit a medicine. */
@AssistedInject
class MedicineEditViewModel(
    @Assisted private val medicineId: Long?,
    private val repository: MedicineRepository,
    private val saveMedicine: SaveMedicine,
) : MviViewModel<MedicineEditState, MedicineEditIntent, MedicineEditEffect>(MedicineEditState(isNew = medicineId == null)) {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class, binding = binding<ManualViewModelAssistedFactory>())
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(medicineId: Long?): MedicineEditViewModel
    }

    init {
        if (medicineId == null) reduce { copy(loading = false) } else viewModelScope.launch { load(medicineId) }
    }

    private suspend fun load(id: Long) {
        val medicine = repository.medicine(id)
        reduce {
            if (medicine == null) {
                copy(loading = false)
            } else {
                copy(
                    loading = false,
                    formVersion = formVersion + 1,
                    name = medicine.name,
                    dose = medicine.dose,
                    times = medicine.times.ifEmpty { listOf(LocalTime(8, 0)) },
                    days = medicine.days,
                    trackStock = medicine.stock != null,
                    stock = medicine.stock,
                    perDose = medicine.perDose,
                    refillAt = medicine.refillAt,
                )
            }
        }
    }

    override suspend fun handle(intent: MedicineEditIntent) {
        when (intent) {
            is MedicineEditIntent.Name -> edit { copy(name = intent.text) }
            is MedicineEditIntent.Dose -> reduce { copy(dose = intent.text) }
            is MedicineEditIntent.ExpandTime -> reduce { copy(expandedTime = intent.index) }
            is MedicineEditIntent.ChangeTime -> edit {
                copy(times = times.mapIndexed { i, time -> if (i == intent.index) intent.time else time })
            }
            MedicineEditIntent.AddTime -> edit {
                val next = SUGGESTED_TIMES.firstOrNull { it !in times } ?: LocalTime(12, 0)
                copy(times = times + next, expandedTime = times.size)
            }
            is MedicineEditIntent.RemoveTime -> edit {
                copy(times = times.filterIndexed { i, _ -> i != intent.index }, expandedTime = null)
            }
            is MedicineEditIntent.ToggleDay -> edit {
                copy(days = if (intent.day in days) days - intent.day else days + intent.day)
            }
            is MedicineEditIntent.TrackStock -> edit { copy(trackStock = intent.on) }
            is MedicineEditIntent.Stock -> edit { copy(stock = intent.count) }
            is MedicineEditIntent.PerDose -> reduce { copy(perDose = intent.count.coerceIn(1, 20)) }
            is MedicineEditIntent.RefillAt -> reduce { copy(refillAt = intent.count.coerceIn(0, 999)) }
            MedicineEditIntent.Save -> save()
            MedicineEditIntent.Back -> send(MedicineEditEffect.Done)
        }
    }

    /** A change that may fix a problem: once Save was tapped, the problems list follows the form. */
    private fun edit(change: MedicineEditState.() -> MedicineEditState) = reduce {
        val next = change()
        if (next.errors.isEmpty()) next else next.copy(errors = saveMedicine.check(next.draft(), next.trackStock))
    }

    private suspend fun save() {
        val current = state.value
        if (current.saving || current.loading) return
        reduce { copy(saving = true) }
        val errors = saveMedicine(medicineId, current.draft(), current.trackStock)
        reduce { copy(saving = false, errors = errors) }
        if (errors.isEmpty()) send(MedicineEditEffect.Done)
    }

    private fun MedicineEditState.draft() = MedicineDraft(
        name = name,
        dose = dose,
        times = times,
        days = days,
        perDose = perDose,
        stock = stock,
        refillAt = refillAt,
    )

    private companion object {
        val SUGGESTED_TIMES = listOf(LocalTime(8, 0), LocalTime(20, 0), LocalTime(14, 0), LocalTime(22, 0), LocalTime(12, 0), LocalTime(18, 0))
    }
}
