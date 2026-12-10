package app.daylo.feature.medicine.impl.presentation

import androidx.lifecycle.viewModelScope
import app.daylo.core.common.AppClock
import app.daylo.core.common.localNow
import app.daylo.core.ui.MviViewModel
import app.daylo.feature.medicine.impl.domain.AddStock
import app.daylo.feature.medicine.impl.domain.DeleteMedicine
import app.daylo.feature.medicine.impl.domain.DoseCalendar
import app.daylo.feature.medicine.impl.domain.DoseState
import app.daylo.feature.medicine.impl.domain.Medicine
import app.daylo.feature.medicine.impl.domain.MedicineRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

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

@AssistedInject
class MedicineDetailViewModel(
    @Assisted private val medicineId: Long,
    private val repository: MedicineRepository,
    private val addStock: AddStock,
    private val deleteMedicine: DeleteMedicine,
    private val clock: AppClock,
) : MviViewModel<MedicineDetailState, MedicineDetailIntent, MedicineDetailEffect>(MedicineDetailState()) {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class, binding = binding<ManualViewModelAssistedFactory>())
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(medicineId: Long): MedicineDetailViewModel
    }

    init {
        val days = DoseCalendar.lastSevenDays(clock.localNow().date)
        viewModelScope.launch {
            combine(
                repository.observeMedicines().map { list -> list.firstOrNull { it.id == medicineId } },
                repository.observeRecords(days.first(), days.last()),
            ) { medicine, records -> medicine to records }
                .collect { (medicine, records) ->
                    val now = clock.localNow()
                    val history = if (medicine == null) {
                        emptyList()
                    } else {
                        days.reversed().mapNotNull { date ->
                            DoseCalendar.slotsOn(date, listOf(medicine), records, now)
                                .map { HistoryDose(it.time, it.state) }
                                .takeIf { it.isNotEmpty() }
                                ?.let { HistoryDay(date, it) }
                        }
                    }
                    reduce { copy(loading = false, medicine = medicine, history = history) }
                }
        }
    }

    override suspend fun handle(intent: MedicineDetailIntent) {
        when (intent) {
            is MedicineDetailIntent.AddStock -> addStock(medicineId, intent.amount)
            MedicineDetailIntent.Edit -> send(MedicineDetailEffect.Edit(medicineId))
            MedicineDetailIntent.AskDelete -> reduce { copy(confirmDelete = true) }
            MedicineDetailIntent.CancelDelete -> reduce { copy(confirmDelete = false) }
            MedicineDetailIntent.ConfirmDelete -> {
                deleteMedicine(medicineId)
                send(MedicineDetailEffect.Close)
            }
            MedicineDetailIntent.Back -> send(MedicineDetailEffect.Close)
        }
    }
}
