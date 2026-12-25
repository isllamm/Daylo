package app.daylo.feature.bills.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.AppConfig
import app.daylo.core.designsystem.component.DayloAmountField
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChoiceChip
import app.daylo.core.designsystem.component.DayloDateField
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloStepper
import app.daylo.core.designsystem.component.DayloSwitchRow
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTimeField
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.dayloShake
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.MoneyInput
import app.daylo.core.ui.currencySymbol
import app.daylo.feature.bills.domain.model.BillCycle
import app.daylo.feature.bills.domain.rules.BillDates
import app.daylo.feature.bills.domain.model.BillError
import app.daylo.feature.bills.domain.model.BillKind
import app.daylo.feature.bills.presentation.resources.Res
import app.daylo.feature.bills.presentation.resources.bills_active
import app.daylo.feature.bills.presentation.resources.bills_active_hint
import app.daylo.feature.bills.presentation.resources.bills_add_title
import app.daylo.feature.bills.presentation.resources.bills_amount
import app.daylo.feature.bills.presentation.resources.bills_cancel
import app.daylo.feature.bills.presentation.resources.bills_days_between
import app.daylo.feature.bills.presentation.resources.bills_delete
import app.daylo.feature.bills.presentation.resources.bills_delete_confirm
import app.daylo.feature.bills.presentation.resources.bills_delete_yes
import app.daylo.feature.bills.presentation.resources.bills_deleted
import app.daylo.feature.bills.presentation.resources.bills_edit_title
import app.daylo.feature.bills.presentation.resources.bills_error_amount
import app.daylo.feature.bills.presentation.resources.bills_error_name
import app.daylo.feature.bills.presentation.resources.bills_every_n_days
import app.daylo.feature.bills.presentation.resources.bills_kind
import app.daylo.feature.bills.presentation.resources.bills_kind_bill
import app.daylo.feature.bills.presentation.resources.bills_kind_subscription
import app.daylo.feature.bills.presentation.resources.bills_name
import app.daylo.feature.bills.presentation.resources.bills_name_hint
import app.daylo.feature.bills.presentation.resources.bills_next_due
import app.daylo.feature.bills.presentation.resources.bills_remind
import app.daylo.feature.bills.presentation.resources.bills_remind_time
import app.daylo.feature.bills.presentation.resources.bills_repeats
import app.daylo.feature.bills.presentation.resources.bills_save
import app.daylo.feature.bills.presentation.resources.bills_saved
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
fun BillEditRoute(
    billId: Long?,
    onDone: () -> Unit,
    viewModel: BillEditViewModel = koinViewModel(
        key = "bill-edit-$billId",
    ) { parametersOf(billId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            BillEditEffect.Saved -> toast.show(getString(Res.string.bills_saved))
            BillEditEffect.Deleted -> toast.show(getString(Res.string.bills_deleted))
            BillEditEffect.Back -> Unit
        }
        onDone()
    }
    BillEditScreen(state, viewModel::onIntent)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillEditScreen(
    state: BillEditState,
    onIntent: (BillEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLocale.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val color = DayloSection.Bills.color

    val name = remember(state.formVersion) { TextFieldState(state.name) }
    val amount = remember(state.formVersion) { TextFieldState(state.amount?.let { MoneyInput.text(it, language) }.orEmpty()) }
    LaunchedEffect(name) { snapshotFlow { name.text.toString() }.collect { onIntent(BillEditIntent.Name(it)) } }
    LaunchedEffect(amount) { snapshotFlow { MoneyInput.parse(amount.text) }.collect { onIntent(BillEditIntent.Amount(it)) } }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = maxOf(keyboard, 24.dp) + 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DayloTopBar(
                title = stringResource(if (state.isNew) Res.string.bills_add_title else Res.string.bills_edit_title),
                onBack = { onIntent(BillEditIntent.Back) },
            )
        }
        if (state.loading) return@LazyColumn

        item { DayloSectionLabel(stringResource(Res.string.bills_name)) }
        item {
            Column(Modifier.dayloShake(BillError.NameMissing.takeIf { it in state.errors }), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DayloTextField(
                    state = name,
                    placeholder = stringResource(Res.string.bills_name_hint),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    inputTransformation = InputTransformation.maxLengthTrim(40),
                )
                ErrorText(BillError.NameMissing in state.errors, stringResource(Res.string.bills_error_name))
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.bills_amount)) }
        item {
            Column(Modifier.dayloShake(BillError.AmountMissing.takeIf { it in state.errors }), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DayloAmountField(state = amount, currency = currencySymbol(), imeAction = ImeAction.Done)
                ErrorText(BillError.AmountMissing in state.errors, stringResource(Res.string.bills_error_amount))
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.bills_kind)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BillKind.entries.forEach { kind ->
                    DayloChoiceChip(
                        text = stringResource(if (kind == BillKind.Bill) Res.string.bills_kind_bill else Res.string.bills_kind_subscription),
                        selected = state.kind == kind,
                        onClick = { onIntent(BillEditIntent.Kind(kind)) },
                        color = color,
                        showDot = false,
                    )
                }
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.bills_repeats)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BillCycle.entries.forEach { cycle ->
                        DayloChoiceChip(
                            text = if (cycle == BillCycle.EveryDays) stringResource(Res.string.bills_every_n_days) else cycleText(cycle, state.everyDays),
                            selected = state.cycle == cycle,
                            onClick = { onIntent(BillEditIntent.Cycle(cycle)) },
                            color = color,
                            showDot = false,
                        )
                    }
                }
                if (state.cycle == BillCycle.EveryDays) {
                    DayloStepper(
                        value = state.everyDays,
                        onValueChange = { onIntent(BillEditIntent.EveryDays(it)) },
                        valueText = cycleText(BillCycle.EveryDays, state.everyDays),
                        range = BillDates.EVERY_DAYS_RANGE,
                        label = stringResource(Res.string.bills_days_between),
                    )
                }
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.bills_next_due)) }
        item {
            DayloDateField(
                date = state.nextDue,
                onDateChange = { onIntent(BillEditIntent.NextDue(it)) },
                expanded = state.dateExpanded,
                onExpandedChange = { onIntent(BillEditIntent.ExpandDate(it)) },
                firstDayOfWeek = AppConfig.firstDayOfWeek,
                today = state.today,
                color = color,
            )
        }

        item { DayloSectionLabel(stringResource(Res.string.bills_remind)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BillDates.REMIND_DAYS.forEach { days ->
                        DayloChoiceChip(
                            text = remindText(days),
                            selected = state.remindDaysBefore == days,
                            onClick = { onIntent(BillEditIntent.RemindDays(days)) },
                            color = color,
                            showDot = false,
                        )
                    }
                }
                DayloTimeField(
                    hour = state.remindAt.hour,
                    minute = state.remindAt.minute,
                    onTimeChange = { hour, minute -> onIntent(BillEditIntent.RemindAt(LocalTime(hour, minute))) },
                    expanded = state.timeExpanded,
                    onExpandedChange = { onIntent(BillEditIntent.ExpandTime(it)) },
                    label = stringResource(Res.string.bills_remind_time),
                )
            }
        }

        if (!state.isNew) {
            item {
                DayloCard {
                    DayloSwitchRow(
                        title = stringResource(Res.string.bills_active),
                        subtitle = stringResource(Res.string.bills_active_hint),
                        checked = state.active,
                        onCheckedChange = { onIntent(BillEditIntent.Active(it)) },
                        color = color,
                    )
                }
            }
        }

        item {
            DayloPillButton(
                text = stringResource(Res.string.bills_save),
                onClick = { onIntent(BillEditIntent.Save) },
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!state.isNew) {
            item {
                if (state.confirmDelete) {
                    DayloCard {
                        DayloText(stringResource(Res.string.bills_delete_confirm, state.name), style = Daylo.type.heading)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DayloPillButton(
                                text = stringResource(Res.string.bills_delete_yes),
                                onClick = { onIntent(BillEditIntent.ConfirmDelete) },
                                color = DayloPalette.Coral,
                                compact = true,
                            )
                            DayloPillButton(
                                text = stringResource(Res.string.bills_cancel),
                                onClick = { onIntent(BillEditIntent.CancelDelete) },
                                color = Daylo.colors.surfaceAlt,
                                compact = true,
                            )
                        }
                    }
                } else {
                    DayloPillButton(
                        text = stringResource(Res.string.bills_delete),
                        onClick = { onIntent(BillEditIntent.Delete) },
                        color = Daylo.colors.surfaceAlt,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorText(show: Boolean, text: String) {
    if (show) DayloText(text, style = Daylo.type.caption, color = DayloPalette.Coral)
}
