package app.daylo.feature.savings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.Money
import app.daylo.core.designsystem.component.DayloAmountField
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloFoilStyle
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloLoadingCards
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloProgressBar
import app.daylo.core.designsystem.component.DayloRollingNumber
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.dayloConfetti
import app.daylo.core.designsystem.component.dayloFoil
import app.daylo.core.designsystem.component.dayloShake
import app.daylo.core.designsystem.component.dayloTextShine
import app.daylo.core.designsystem.component.dayloTilt
import app.daylo.core.designsystem.component.rememberDayloConfettiState
import app.daylo.core.designsystem.component.rememberDayloTiltState
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.accent
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.MoneyInput
import app.daylo.core.ui.currencySymbol
import app.daylo.core.ui.dayMonthYear
import app.daylo.core.ui.moneyText
import app.daylo.core.ui.moneyTextShort
import app.daylo.feature.savings.domain.model.MoveError
import app.daylo.feature.savings.domain.model.SavingsGoal
import app.daylo.feature.savings.domain.rules.SavingsMath
import app.daylo.feature.savings.presentation.resources.Res
import app.daylo.feature.savings.presentation.resources.savings_added
import app.daylo.feature.savings.presentation.resources.savings_cancel
import app.daylo.feature.savings.presentation.resources.savings_date_passed
import app.daylo.feature.savings.presentation.resources.savings_edit
import app.daylo.feature.savings.presentation.resources.savings_error_amount
import app.daylo.feature.savings.presentation.resources.savings_error_not_enough
import app.daylo.feature.savings.presentation.resources.savings_history
import app.daylo.feature.savings.presentation.resources.savings_history_in
import app.daylo.feature.savings.presentation.resources.savings_history_out
import app.daylo.feature.savings.presentation.resources.savings_move_title
import app.daylo.feature.savings.presentation.resources.savings_no_history
import app.daylo.feature.savings.presentation.resources.savings_not_found
import app.daylo.feature.savings.presentation.resources.savings_per_month
import app.daylo.feature.savings.presentation.resources.savings_put_in
import app.daylo.feature.savings.presentation.resources.savings_reached
import app.daylo.feature.savings.presentation.resources.savings_remove_entry
import app.daylo.feature.savings.presentation.resources.savings_remove_yes
import app.daylo.feature.savings.presentation.resources.savings_take_out
import app.daylo.feature.savings.presentation.resources.savings_taken
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
fun SavingsGoalRoute(
    goalId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    viewModel: SavingsGoalViewModel = koinViewModel(
        key = "savings-goal-$goalId",
    ) { parametersOf(goalId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is SavingsGoalEffect.Moved -> toast.show(
                getString(if (effect.takenOut) Res.string.savings_taken else Res.string.savings_added, effect.goalName),
            )
            SavingsGoalEffect.Edit -> onEdit()
            SavingsGoalEffect.Back -> onBack()
        }
    }
    SavingsGoalScreen(state, viewModel::onIntent)
}

@Composable
fun SavingsGoalScreen(
    state: SavingsGoalState,
    onIntent: (SavingsGoalIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLocale.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val goal = state.goal
    val confetti = rememberDayloConfettiState()
    val reached = goal?.reached == true
    var wasReached by remember { mutableStateOf(reached) }
    LaunchedEffect(reached, state.loading) {
        if (!state.loading && reached && !wasReached) confetti.celebrate()
        wasReached = reached
    }

    val amount = remember(state.formVersion) { TextFieldState(state.amount?.let { MoneyInput.text(it, language) }.orEmpty()) }
    LaunchedEffect(amount) { snapshotFlow { MoneyInput.parse(amount.text) }.collect { onIntent(SavingsGoalIntent.Amount(it)) } }

    Box(modifier.fillMaxSize().dayloConfetti(confetti)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = maxOf(keyboard, 24.dp) + 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DayloTopBar(
                    title = goal?.name.orEmpty(),
                    onBack = { onIntent(SavingsGoalIntent.Back) },
                    trailing = if (goal == null) {
                        null
                    } else {
                        { DayloIconButton(DayloIcons.Edit, stringResource(Res.string.savings_edit), { onIntent(SavingsGoalIntent.Edit) }) }
                    },
                )
            }
            if (state.loading) {
                item { DayloLoadingCards(count = 3) }
                return@LazyColumn
            }
            if (goal == null) {
                item { DayloText(stringResource(Res.string.savings_not_found), color = Daylo.colors.textMuted) }
                return@LazyColumn
            }

            item { ProgressTile(goal, state.today) }

            item { DayloSectionLabel(stringResource(Res.string.savings_move_title)) }
            item {
                DayloCard(Modifier.dayloShake(state.error)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DayloAmountField(state = amount, currency = currencySymbol(), imeAction = ImeAction.Done)
                        when (state.error) {
                            MoveError.AmountMissing -> ErrorText(stringResource(Res.string.savings_error_amount))
                            MoveError.NotEnoughSaved -> ErrorText(stringResource(Res.string.savings_error_not_enough))
                            null -> Unit
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DayloPillButton(
                                text = stringResource(Res.string.savings_put_in),
                                onClick = { onIntent(SavingsGoalIntent.PutIn) },
                                enabled = !state.moving,
                                icon = DayloIcons.Plus,
                                color = DayloSection.Savings.color,
                                modifier = Modifier.weight(1f),
                            )
                            DayloPillButton(
                                text = stringResource(Res.string.savings_take_out),
                                onClick = { onIntent(SavingsGoalIntent.TakeOut) },
                                enabled = !state.moving,
                                icon = DayloIcons.Minus,
                                color = Daylo.colors.surfaceAlt,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item { DayloSectionLabel(stringResource(Res.string.savings_history)) }
            item {
                DayloCard {
                    if (state.history.isEmpty()) {
                        DayloText(stringResource(Res.string.savings_no_history), color = Daylo.colors.textMuted)
                    }
                    state.history.forEachIndexed { index, row ->
                        HistoryRow(row, confirming = state.confirmRemove == row.id, showDivider = index > 0, onIntent = onIntent)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressTile(goal: SavingsGoal, today: LocalDate) {
    val accent = DayloSection.Savings.accent()
    val language = LocalAppLocale.current
    val tilt = rememberDayloTiltState()
    DayloTile(
        color = accent,
        modifier = Modifier
            .dayloTilt(tilt)
            .dayloFoil(tilt, style = DayloFoilStyle.Glitter, enabled = goal.reached),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayloText(percentText(goal), style = Daylo.type.label, color = accent, modifier = Modifier.weight(1f))
            if (goal.reached) {
                DayloChip(
                    stringResource(Res.string.savings_reached),
                    accent,
                    modifier = Modifier.dayloTextShine(enabled = true),
                )
            }
        }
        DayloRollingNumber(
            value = goal.saved.piasters,
            style = Daylo.type.display,
            color = Daylo.colors.text,
            format = { piasters -> DayloFormat.money(Money(piasters), language, showPiasters = false) },
        )
        DayloText(ofTargetText(goal), style = Daylo.type.label, color = Daylo.colors.textMuted)
        DayloProgressBar(goal.progress, Modifier.padding(top = 8.dp, bottom = 4.dp), color = accent)
        val deadline = goal.deadline
        if (deadline != null) {
            DayloText(byDateText(deadline), style = Daylo.type.label, color = Daylo.colors.textMuted)
            val perMonth = SavingsMath.perMonth(goal, today)
            when {
                perMonth != null -> DayloText(stringResource(Res.string.savings_per_month, moneyTextShort(perMonth)))
                !goal.reached && deadline < today -> DayloText(stringResource(Res.string.savings_date_passed), color = Daylo.colors.rose)
            }
        }
    }
}

@Composable
private fun HistoryRow(row: SavingsHistoryRow, confirming: Boolean, showDivider: Boolean, onIntent: (SavingsGoalIntent) -> Unit) {
    val takenOut = row.amount.isNegative
    val date = DayloFormat.dayMonthYear(row.date, LocalAppLocale.current)
    Column {
        DayloListRow(
            title = (if (takenOut) "− " else "+ ") + moneyTextShort(if (takenOut) -row.amount else row.amount),
            subtitle = stringResource(if (takenOut) Res.string.savings_history_out else Res.string.savings_history_in, date),
            showDivider = showDivider,
            leading = {
                DayloIconSquare(
                    if (takenOut) DayloIcons.Minus else DayloIcons.Plus,
                    if (takenOut) Daylo.colors.surfaceAlt else DayloSection.Savings.color,
                    size = 40.dp,
                    iconSize = 20.dp,
                )
            },
            trailing = {
                DayloIconButton(
                    icon = DayloIcons.Close,
                    contentDescription = stringResource(Res.string.savings_remove_entry),
                    onClick = { onIntent(SavingsGoalIntent.AskRemove(row.id)) },
                    color = Daylo.colors.surfaceAlt,
                )
            },
        )
        if (confirming) {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayloPillButton(
                    text = stringResource(Res.string.savings_remove_yes),
                    onClick = { onIntent(SavingsGoalIntent.ConfirmRemove) },
                    color = DayloPalette.Coral,
                    compact = true,
                )
                DayloPillButton(
                    text = stringResource(Res.string.savings_cancel),
                    onClick = { onIntent(SavingsGoalIntent.CancelRemove) },
                    color = Daylo.colors.surfaceAlt,
                    compact = true,
                )
            }
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    DayloText(text, style = Daylo.type.caption, color = DayloPalette.Coral)
}
