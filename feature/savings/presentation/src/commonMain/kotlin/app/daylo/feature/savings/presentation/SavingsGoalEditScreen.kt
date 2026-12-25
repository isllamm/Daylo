package app.daylo.feature.savings.presentation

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
import app.daylo.core.designsystem.component.DayloDateField
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloSwitchRow
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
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
import app.daylo.feature.savings.domain.model.GoalError
import app.daylo.feature.savings.presentation.resources.Res
import app.daylo.feature.savings.presentation.resources.savings_add_title
import app.daylo.feature.savings.presentation.resources.savings_cancel
import app.daylo.feature.savings.presentation.resources.savings_date
import app.daylo.feature.savings.presentation.resources.savings_delete
import app.daylo.feature.savings.presentation.resources.savings_delete_confirm
import app.daylo.feature.savings.presentation.resources.savings_delete_yes
import app.daylo.feature.savings.presentation.resources.savings_deleted
import app.daylo.feature.savings.presentation.resources.savings_edit_title
import app.daylo.feature.savings.presentation.resources.savings_error_name
import app.daylo.feature.savings.presentation.resources.savings_error_target
import app.daylo.feature.savings.presentation.resources.savings_has_date
import app.daylo.feature.savings.presentation.resources.savings_name
import app.daylo.feature.savings.presentation.resources.savings_name_hint
import app.daylo.feature.savings.presentation.resources.savings_save
import app.daylo.feature.savings.presentation.resources.savings_saved
import app.daylo.feature.savings.presentation.resources.savings_target
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Add a goal ([goalId] null) or edit one. [onDeleted] runs instead of [onDone] after a delete. */
@Composable
fun SavingsGoalEditRoute(
    goalId: Long?,
    onDone: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: SavingsGoalEditViewModel = koinViewModel(
        key = "savings-goal-edit-$goalId",
    ) { parametersOf(goalId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SavingsGoalEditEffect.Saved -> {
                toast.show(getString(Res.string.savings_saved))
                onDone()
            }
            SavingsGoalEditEffect.Deleted -> {
                toast.show(getString(Res.string.savings_deleted))
                onDeleted()
            }
            SavingsGoalEditEffect.Back -> onDone()
        }
    }
    SavingsGoalEditScreen(state, viewModel::onIntent)
}

@Composable
fun SavingsGoalEditScreen(
    state: SavingsGoalEditState,
    onIntent: (SavingsGoalEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLocale.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val color = DayloSection.Savings.color

    val name = remember(state.formVersion) { TextFieldState(state.name) }
    val target = remember(state.formVersion) { TextFieldState(state.target?.let { MoneyInput.text(it, language) }.orEmpty()) }
    LaunchedEffect(name) { snapshotFlow { name.text.toString() }.collect { onIntent(SavingsGoalEditIntent.Name(it)) } }
    LaunchedEffect(target) { snapshotFlow { MoneyInput.parse(target.text) }.collect { onIntent(SavingsGoalEditIntent.Target(it)) } }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = maxOf(keyboard, 24.dp) + 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DayloTopBar(
                title = stringResource(if (state.isNew) Res.string.savings_add_title else Res.string.savings_edit_title),
                onBack = { onIntent(SavingsGoalEditIntent.Back) },
            )
        }
        if (state.loading) return@LazyColumn

        item { DayloSectionLabel(stringResource(Res.string.savings_name)) }
        item {
            Column(Modifier.dayloShake(GoalError.NameMissing.takeIf { it in state.errors }), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DayloTextField(
                    state = name,
                    placeholder = stringResource(Res.string.savings_name_hint),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    inputTransformation = InputTransformation.maxLengthTrim(40),
                )
                ErrorText(GoalError.NameMissing in state.errors, stringResource(Res.string.savings_error_name))
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.savings_target)) }
        item {
            Column(Modifier.dayloShake(GoalError.TargetMissing.takeIf { it in state.errors }), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DayloAmountField(state = target, currency = currencySymbol(), imeAction = ImeAction.Done)
                ErrorText(GoalError.TargetMissing in state.errors, stringResource(Res.string.savings_error_target))
            }
        }

        item {
            DayloCard {
                DayloSwitchRow(
                    title = stringResource(Res.string.savings_has_date),
                    checked = state.hasDeadline,
                    onCheckedChange = { onIntent(SavingsGoalEditIntent.HasDeadline(it)) },
                    color = color,
                )
            }
        }
        if (state.hasDeadline) {
            item {
                DayloDateField(
                    date = state.deadline,
                    onDateChange = { onIntent(SavingsGoalEditIntent.Deadline(it)) },
                    expanded = state.dateExpanded,
                    onExpandedChange = { onIntent(SavingsGoalEditIntent.ExpandDate(it)) },
                    firstDayOfWeek = AppConfig.firstDayOfWeek,
                    label = stringResource(Res.string.savings_date),
                    today = state.today,
                    min = state.today,
                    color = color,
                )
            }
        }

        item {
            DayloPillButton(
                text = stringResource(Res.string.savings_save),
                onClick = { onIntent(SavingsGoalEditIntent.Save) },
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!state.isNew) {
            item {
                if (state.confirmDelete) {
                    DayloCard {
                        DayloText(stringResource(Res.string.savings_delete_confirm, state.name), style = Daylo.type.heading)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DayloPillButton(
                                text = stringResource(Res.string.savings_delete_yes),
                                onClick = { onIntent(SavingsGoalEditIntent.ConfirmDelete) },
                                color = DayloPalette.Coral,
                                compact = true,
                            )
                            DayloPillButton(
                                text = stringResource(Res.string.savings_cancel),
                                onClick = { onIntent(SavingsGoalEditIntent.CancelDelete) },
                                color = Daylo.colors.surfaceAlt,
                                compact = true,
                            )
                        }
                    }
                } else {
                    DayloPillButton(
                        text = stringResource(Res.string.savings_delete),
                        onClick = { onIntent(SavingsGoalEditIntent.Delete) },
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
