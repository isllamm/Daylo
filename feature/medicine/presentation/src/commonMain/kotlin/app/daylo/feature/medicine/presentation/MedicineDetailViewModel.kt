package app.daylo.feature.medicine.presentation

import app.daylo.core.common.AppClock
import app.daylo.core.common.localNow
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.ui.UdfViewModel
import app.daylo.feature.medicine.domain.rules.DoseCalendar
import app.daylo.feature.medicine.domain.usecase.AddStockUseCase
import app.daylo.feature.medicine.domain.usecase.DeleteMedicineUseCase
import app.daylo.feature.medicine.domain.usecase.ObserveDoseRecordsUseCase
import app.daylo.feature.medicine.domain.usecase.ObserveMedicinesUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MedicineDetailStore(
    private val medicineId: Long,
    private val observeMedicines: ObserveMedicinesUseCase,
    private val observeDoseRecords: ObserveDoseRecordsUseCase,
    private val addStock: AddStockUseCase,
    private val deleteMedicine: DeleteMedicineUseCase,
    private val clock: AppClock,
) : BaseUdfStore<MedicineDetailState, MedicineDetailIntent, MedicineDetailEffect>(MedicineDetailState()) {

    override fun onStart(scope: CoroutineScope) {
        val days = DoseCalendar.lastSevenDays(clock.localNow().date)
        scope.launch {
            combine(
                observeMedicines().map { list -> list.firstOrNull { it.id == medicineId } },
                observeDoseRecords(days.first(), days.last()),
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

class MedicineDetailViewModel(store: MedicineDetailStore) :
    UdfViewModel<MedicineDetailState, MedicineDetailIntent, MedicineDetailEffect>(store)
