package app.daylo.feature.medicine.presentation

import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.medicine.domain.model.MedicineDraft
import app.daylo.feature.medicine.domain.usecase.GetMedicineUseCase
import app.daylo.feature.medicine.domain.usecase.SaveMedicineUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/** Add ([medicineId] null) or edit a medicine. */
class MedicineEditStore(
    private val medicineId: Long?,
    private val getMedicine: GetMedicineUseCase,
    private val saveMedicine: SaveMedicineUseCase,
) : BaseUdfStore<MedicineEditState, MedicineEditIntent, MedicineEditEffect>(MedicineEditState(isNew = medicineId == null)) {

    override fun onStart(scope: CoroutineScope) {
        if (medicineId == null) {
            reduce { copy(loading = false) }
        } else {
            scope.launch { load(medicineId) }
        }
    }

    private suspend fun load(id: Long) {
        val medicine = getMedicine(id)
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
                    strongAlert = medicine.strongAlert,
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
            is MedicineEditIntent.StrongAlert -> reduce { copy(strongAlert = intent.on) }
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
        strongAlert = strongAlert,
    )

    private companion object {
        val SUGGESTED_TIMES = listOf(LocalTime(8, 0), LocalTime(20, 0), LocalTime(14, 0), LocalTime(22, 0), LocalTime(12, 0), LocalTime(18, 0))
    }
}

class MedicineEditViewModel(store: MedicineEditStore) :
    UdfViewModel<MedicineEditState, MedicineEditIntent, MedicineEditEffect>(store)
