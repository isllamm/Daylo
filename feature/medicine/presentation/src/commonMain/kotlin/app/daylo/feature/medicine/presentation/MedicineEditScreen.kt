package app.daylo.feature.medicine.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.then
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloStepper
import app.daylo.core.designsystem.component.DayloSwitchRow
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTimeField
import app.daylo.core.designsystem.component.DayloToggleChip
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.dayloShake
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.feature.medicine.domain.model.MedicineError
import app.daylo.feature.medicine.presentation.resources.Res
import app.daylo.feature.medicine.presentation.resources.medicine_add_time
import app.daylo.feature.medicine.presentation.resources.medicine_add_title
import app.daylo.feature.medicine.presentation.resources.medicine_alerts_section
import app.daylo.feature.medicine.presentation.resources.medicine_days
import app.daylo.feature.medicine.presentation.resources.medicine_dose
import app.daylo.feature.medicine.presentation.resources.medicine_dose_hint
import app.daylo.feature.medicine.presentation.resources.medicine_edit_title
import app.daylo.feature.medicine.presentation.resources.medicine_error_days
import app.daylo.feature.medicine.presentation.resources.medicine_error_name
import app.daylo.feature.medicine.presentation.resources.medicine_error_stock
import app.daylo.feature.medicine.presentation.resources.medicine_error_times
import app.daylo.feature.medicine.presentation.resources.medicine_name
import app.daylo.feature.medicine.presentation.resources.medicine_name_hint
import app.daylo.feature.medicine.presentation.resources.medicine_per_dose
import app.daylo.feature.medicine.presentation.resources.medicine_refill_at
import app.daylo.feature.medicine.presentation.resources.medicine_remove_time
import app.daylo.feature.medicine.presentation.resources.medicine_save
import app.daylo.feature.medicine.presentation.resources.medicine_stock
import app.daylo.feature.medicine.presentation.resources.medicine_stock_now
import app.daylo.feature.medicine.presentation.resources.medicine_strong_alert
import app.daylo.feature.medicine.presentation.resources.medicine_strong_alert_hint
import app.daylo.feature.medicine.presentation.resources.medicine_time_n
import app.daylo.feature.medicine.presentation.resources.medicine_times
import app.daylo.feature.medicine.presentation.resources.medicine_track_stock
import app.daylo.feature.medicine.presentation.resources.medicine_track_stock_hint
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

@Composable
fun MedicineEditRoute(
    medicineId: Long?,
    onDone: () -> Unit,
    viewModel: MedicineEditViewModel = koinViewModel(
        key = "medicine-edit-$medicineId",
    ) { parametersOf(medicineId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MedicineEditEffect.Done -> onDone()
        }
    }
    MedicineEditScreen(state, viewModel::onIntent)
}

private val DigitsOnly = InputTransformation {
    if (!asCharSequence().all { it.isDigit() }) revertAllChanges()
}

/** Reads digits in any script ("30" or "٣٠"). */
private fun CharSequence.toCount(): Int? =
    if (isEmpty()) null else fold(0) { total, char -> total * 10 + char.digitToInt() }

@Composable
fun MedicineEditScreen(
    state: MedicineEditState,
    onIntent: (MedicineEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLocale.current
    val numbers = LocalDayloNumbers.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()

    // The text boxes keep their own text; they start again only when a saved medicine finishes loading.
    val name = remember(state.formVersion) { TextFieldState(state.name) }
    val dose = remember(state.formVersion) { TextFieldState(state.dose) }
    val stock = remember(state.formVersion) {
        TextFieldState(state.stock?.let { DayloFormat.plainNumber(it.toLong(), language) }.orEmpty())
    }
    LaunchedEffect(name) { snapshotFlow { name.text.toString() }.collect { onIntent(MedicineEditIntent.Name(it)) } }
    LaunchedEffect(dose) { snapshotFlow { dose.text.toString() }.collect { onIntent(MedicineEditIntent.Dose(it)) } }
    LaunchedEffect(stock) { snapshotFlow { stock.text.toCount() }.collect { onIntent(MedicineEditIntent.Stock(it)) } }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = maxOf(keyboard, 24.dp) + 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DayloTopBar(
                title = stringResource(if (state.isNew) Res.string.medicine_add_title else Res.string.medicine_edit_title),
                onBack = { onIntent(MedicineEditIntent.Back) },
            )
        }
        if (state.loading) return@LazyColumn

        item { DayloSectionLabel(stringResource(Res.string.medicine_name)) }
        item {
            Column(Modifier.dayloShake(MedicineError.NameMissing.takeIf { it in state.errors }), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DayloTextField(
                    state = name,
                    placeholder = stringResource(Res.string.medicine_name_hint),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    inputTransformation = InputTransformation.maxLengthTrim(60),
                )
                ErrorText(MedicineError.NameMissing in state.errors, stringResource(Res.string.medicine_error_name))
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.medicine_dose)) }
        item {
            DayloTextField(
                state = dose,
                placeholder = stringResource(Res.string.medicine_dose_hint),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                inputTransformation = InputTransformation.maxLengthTrim(60),
            )
        }

        item { DayloSectionLabel(stringResource(Res.string.medicine_times)) }
        itemsIndexed(state.times) { index, time ->
            DayloTimeField(
                hour = time.hour,
                minute = time.minute,
                onTimeChange = { hour, minute -> onIntent(MedicineEditIntent.ChangeTime(index, LocalTime(hour, minute))) },
                expanded = state.expandedTime == index,
                onExpandedChange = { onIntent(MedicineEditIntent.ExpandTime(if (it) index else null)) },
                label = stringResource(Res.string.medicine_time_n, numbers((index + 1).toLong())),
                trailing = if (state.times.size > 1) {
                    {
                        DayloIconButton(
                            icon = DayloIcons.Close,
                            contentDescription = stringResource(Res.string.medicine_remove_time),
                            onClick = { onIntent(MedicineEditIntent.RemoveTime(index)) },
                        )
                    }
                } else {
                    null
                },
            )
        }
        item {
            Column(Modifier.dayloShake(MedicineError.NoTimes.takeIf { it in state.errors }), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DayloPillButton(
                    text = stringResource(Res.string.medicine_add_time),
                    onClick = { onIntent(MedicineEditIntent.AddTime) },
                    icon = DayloIcons.Plus,
                    color = DayloSection.Medicine.color,
                    compact = true,
                )
                ErrorText(MedicineError.NoTimes in state.errors, stringResource(Res.string.medicine_error_times))
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.medicine_days)) }
        item {
            Column(Modifier.dayloShake(MedicineError.NoDays.takeIf { it in state.errors }), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    weekDays.forEach { day ->
                        DayloToggleChip(
                            text = stringResource(day.narrow()),
                            selected = day in state.days,
                            onSelectedChange = { onIntent(MedicineEditIntent.ToggleDay(day)) },
                            contentDescription = stringResource(day.full()),
                            color = DayloSection.Medicine.color,
                        )
                    }
                }
                DayloText(state.days.text(), style = Daylo.type.caption, color = Daylo.colors.textMuted)
                ErrorText(MedicineError.NoDays in state.errors, stringResource(Res.string.medicine_error_days))
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.medicine_alerts_section)) }
        item {
            DayloCard {
                DayloSwitchRow(
                    title = stringResource(Res.string.medicine_strong_alert),
                    subtitle = stringResource(Res.string.medicine_strong_alert_hint),
                    checked = state.strongAlert,
                    onCheckedChange = { onIntent(MedicineEditIntent.StrongAlert(it)) },
                    color = DayloPalette.Yellow,
                )
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.medicine_stock)) }
        item {
            DayloCard(Modifier.dayloShake(MedicineError.StockMissing.takeIf { it in state.errors })) {
                DayloSwitchRow(
                    title = stringResource(Res.string.medicine_track_stock),
                    subtitle = stringResource(Res.string.medicine_track_stock_hint),
                    checked = state.trackStock,
                    onCheckedChange = { onIntent(MedicineEditIntent.TrackStock(it)) },
                    color = DayloSection.Medicine.color,
                )
                if (state.trackStock) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DayloText(stringResource(Res.string.medicine_stock_now), style = Daylo.type.caption, color = Daylo.colors.textMuted)
                        DayloTextField(
                            state = stock,
                            placeholder = numbers(30L),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            inputTransformation = InputTransformation.maxLengthTrim(5).then(DigitsOnly),
                        )
                        ErrorText(MedicineError.StockMissing in state.errors, stringResource(Res.string.medicine_error_stock))
                        DayloStepper(
                            value = state.perDose,
                            onValueChange = { onIntent(MedicineEditIntent.PerDose(it)) },
                            valueText = numbers(state.perDose.toLong()),
                            range = 1..20,
                            label = stringResource(Res.string.medicine_per_dose),
                        )
                        DayloStepper(
                            value = state.refillAt,
                            onValueChange = { onIntent(MedicineEditIntent.RefillAt(it)) },
                            valueText = numbers(state.refillAt.toLong()),
                            range = 0..999,
                            label = stringResource(Res.string.medicine_refill_at),
                        )
                    }
                }
            }
        }

        item {
            DayloPillButton(
                text = stringResource(Res.string.medicine_save),
                onClick = { onIntent(MedicineEditIntent.Save) },
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ErrorText(visible: Boolean, text: String) {
    if (visible) DayloText(text, style = Daylo.type.caption, color = DayloPalette.Coral)
}
