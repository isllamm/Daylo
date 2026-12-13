package app.daylo.feature.medicine.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.feature.medicine.domain.model.DoseState
import app.daylo.feature.medicine.presentation.resources.Res
import app.daylo.feature.medicine.presentation.resources.medicine_add_stock
import app.daylo.feature.medicine.presentation.resources.medicine_add_stock_label
import app.daylo.feature.medicine.presentation.resources.medicine_cancel
import app.daylo.feature.medicine.presentation.resources.medicine_delete
import app.daylo.feature.medicine.presentation.resources.medicine_delete_confirm
import app.daylo.feature.medicine.presentation.resources.medicine_dose_line
import app.daylo.feature.medicine.presentation.resources.medicine_edit
import app.daylo.feature.medicine.presentation.resources.medicine_history
import app.daylo.feature.medicine.presentation.resources.medicine_list_title
import app.daylo.feature.medicine.presentation.resources.medicine_no_history
import app.daylo.feature.medicine.presentation.resources.medicine_not_found
import app.daylo.feature.medicine.presentation.resources.medicine_per_dose_value
import app.daylo.feature.medicine.presentation.resources.medicine_refill_soon
import app.daylo.feature.medicine.presentation.resources.medicine_stock_not_tracked
import app.daylo.feature.medicine.presentation.resources.medicine_stock_section
import app.daylo.feature.medicine.presentation.resources.medicine_stock_value
import app.daylo.feature.medicine.presentation.resources.medicine_strong_alert_badge
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.jetbrains.compose.resources.stringResource

@Composable
fun MedicineDetailRoute(
    medicineId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    viewModel: MedicineDetailViewModel = koinViewModel(
        key = "medicine-detail-$medicineId",
    ) { parametersOf(medicineId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is MedicineDetailEffect.Edit -> onEdit(effect.medicineId)
            MedicineDetailEffect.Close -> onBack()
        }
    }
    MedicineDetailScreen(state, viewModel::onIntent)
}

private val StockSteps = listOf(10, 30, 60)

@Composable
fun MedicineDetailScreen(
    state: MedicineDetailState,
    onIntent: (MedicineDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val numbers = LocalDayloNumbers.current
    val language = LocalAppLocale.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val medicine = state.medicine
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = LocalTabBarInset.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DayloTopBar(
                title = medicine?.name ?: stringResource(Res.string.medicine_list_title),
                onBack = { onIntent(MedicineDetailIntent.Back) },
            )
        }
        if (state.loading) return@LazyColumn
        if (medicine == null) {
            item { DayloText(stringResource(Res.string.medicine_not_found), color = Daylo.colors.textMuted) }
            return@LazyColumn
        }

        item {
            DayloCard {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    DayloIconSquare(
                        if (medicine.strongAlert) DayloIcons.Alarm else DayloIcons.Pill,
                        if (medicine.strongAlert) DayloPalette.Yellow else DayloSection.Medicine.color,
                    )
                    Column(Modifier.weight(1f)) {
                        if (medicine.dose.isNotBlank()) DayloText(medicine.dose, style = Daylo.type.heading)
                        DayloText(
                            stringResource(Res.string.medicine_dose_line, medicine.times.text(), medicine.days.text()),
                            color = Daylo.colors.textMuted,
                        )
                    }
                    if (medicine.strongAlert) DayloChip(stringResource(Res.string.medicine_strong_alert_badge), DayloPalette.Yellow)
                }
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.medicine_stock_section)) }
        item {
            DayloCard {
                val stock = medicine.stock
                if (stock == null) {
                    DayloText(stringResource(Res.string.medicine_stock_not_tracked), color = Daylo.colors.textMuted)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayloText(
                            stringResource(Res.string.medicine_stock_value, numbers(stock.toLong()), numbers(medicine.refillAt.toLong())),
                            style = Daylo.type.heading,
                            modifier = Modifier.weight(1f),
                        )
                        if (medicine.needsRefill) DayloChip(stringResource(Res.string.medicine_refill_soon), DayloPalette.Yellow)
                    }
                    DayloText(
                        stringResource(Res.string.medicine_per_dose_value, numbers(medicine.perDose.toLong())),
                        color = Daylo.colors.textMuted,
                    )
                    val addLabel = stringResource(Res.string.medicine_add_stock_label)
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StockSteps.forEach { amount ->
                            val text = stringResource(Res.string.medicine_add_stock, numbers(amount.toLong()))
                            DayloPillButton(
                                text = text,
                                onClick = { onIntent(MedicineDetailIntent.AddStock(amount)) },
                                color = DayloSection.Medicine.color,
                                compact = true,
                                modifier = Modifier.semantics { contentDescription = "$addLabel $text" },
                            )
                        }
                    }
                }
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.medicine_history)) }
        item {
            DayloCard {
                if (state.history.isEmpty()) {
                    DayloText(stringResource(Res.string.medicine_no_history), color = Daylo.colors.textMuted)
                }
                state.history.forEach { day ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        DayloText(DayloFormat.longDate(day.date, language), modifier = Modifier.weight(1f))
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            day.doses.forEach { dose ->
                                DayloText(
                                    listOfNotNull(dose.time.text(), dose.state.label()).joinToString(" · "),
                                    style = Daylo.type.caption,
                                    color = when (dose.state) {
                                        DoseState.Missed -> DayloPalette.Coral
                                        DoseState.Taken -> Daylo.colors.text
                                        else -> Daylo.colors.textMuted
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            DayloPillButton(
                text = stringResource(Res.string.medicine_edit),
                onClick = { onIntent(MedicineDetailIntent.Edit) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            if (state.confirmDelete) {
                DayloCard {
                    DayloText(stringResource(Res.string.medicine_delete_confirm, medicine.name), style = Daylo.type.heading)
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayloPillButton(
                            text = stringResource(Res.string.medicine_delete),
                            onClick = { onIntent(MedicineDetailIntent.ConfirmDelete) },
                            color = DayloPalette.Coral,
                            compact = true,
                        )
                        TextAction(stringResource(Res.string.medicine_cancel), onClick = { onIntent(MedicineDetailIntent.CancelDelete) })
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextAction(stringResource(Res.string.medicine_delete), onClick = { onIntent(MedicineDetailIntent.AskDelete) })
                }
            }
        }
    }
}
